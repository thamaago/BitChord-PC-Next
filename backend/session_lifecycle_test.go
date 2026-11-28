package main

import (
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/gorilla/websocket"

	"github.com/KabirSinghBhatia/BitChord/backend/party"
	"github.com/KabirSinghBhatia/BitChord/backend/protocol"
)

func openPartySocket(t *testing.T, base, code, token string) *websocket.Conn {
	t.Helper()
	conn, _, err := websocket.DefaultDialer.Dial(
		"ws"+strings.TrimPrefix(base, "http")+"/ws/parties/"+code,
		http.Header{"Authorization": {"Bearer " + token}},
	)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = conn.Close() })
	_ = conn.SetReadDeadline(time.Now().Add(2 * time.Second))
	var frame map[string]interface{}
	if err := conn.ReadJSON(&frame); err != nil {
		t.Fatal(err)
	}
	if frame["type"] != protocol.FrameWelcome {
		t.Fatalf("expected welcome, got %v", frame)
	}
	return conn
}

func TestLeaveClosesExistingHostSocket(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()
	p, err := store.Create()
	if err != nil {
		t.Fatal(err)
	}
	p.Lock()
	host, err := p.Join("host", "leave-host", "Host", nil)
	if err != nil {
		p.Unlock()
		t.Fatal(err)
	}
	guest, err := p.Join("guest", "leave-guest", "Guest", nil)
	p.Unlock()
	if err != nil {
		t.Fatal(err)
	}
	conn := openPartySocket(t, ts.URL, p.Code, host.Token)
	req, _ := http.NewRequest(http.MethodPost, ts.URL+"/api/parties/"+p.Code+"/leave", nil)
	req.Header.Set("Authorization", "Bearer "+host.Token)
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		t.Fatalf("leave: %d", res.StatusCode)
	}
	// A bye is advisory; the server must actually end the connection too.
	for {
		var frame map[string]interface{}
		if err := conn.ReadJSON(&frame); err != nil {
			if timeout, ok := err.(interface{ Timeout() bool }); ok && timeout.Timeout() {
				t.Fatal("leaving socket remained open")
			}
			break
		}
	}
	p.Lock()
	defer p.Unlock()
	if p.Members[host.MemberId] != nil || !guest.IsHost {
		t.Fatal("membership/host transfer failed")
	}
}

func TestReplacedSocketCannotMarkSuccessorOffline(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()
	p, err := store.Create()
	if err != nil {
		t.Fatal(err)
	}
	p.Lock()
	member, err := p.Join("user", "reconnect-device", "Listener", nil)
	p.Unlock()
	if err != nil {
		t.Fatal(err)
	}
	old := openPartySocket(t, ts.URL, p.Code, member.Token)
	next := openPartySocket(t, ts.URL, p.Code, member.Token)
	// Drain the old socket until the server's replacement close arrives.
	for {
		var frame map[string]interface{}
		if old.ReadJSON(&frame) != nil {
			break
		}
	}
	if err := next.WriteJSON(map[string]interface{}{"type": protocol.FrameSync}); err != nil {
		t.Fatal(err)
	}
	for {
		var frame map[string]interface{}
		if err := next.ReadJSON(&frame); err != nil {
			t.Fatal(err)
		}
		if frame["type"] == protocol.FrameState {
			break
		}
	}
	p.Lock()
	defer p.Unlock()
	if !member.Connected || p.EmptySinceMs != nil {
		t.Fatal("live successor marked offline/empty")
	}
}

// applyControl is also used directly by tests and must not grant revoked hosts
// authority even when no network handler is involved.
func TestRevokedHostCannotControl(t *testing.T) {
	p := party.NewParty("TEST01")
	host, _ := p.Join("host", "d1", "Host", nil)
	guest, _ := p.Join("guest", "d2", "Guest", nil)
	p.Remove(host.MemberId)
	ok, code, _ := applyControl(p, host, protocol.ActionKick, map[string]interface{}{"memberId": guest.MemberId})
	if ok || code != "bad_token" || p.Members[guest.MemberId] == nil {
		t.Fatal("revoked host retained control")
	}
}
