//go:build darwin

package engine

import (
    "errors"
    "net"
    "os"
    "runtime/debug"
    "strconv"
    "sync"

    "github.com/xtls/xray-core/core"
    _ "github.com/xtls/xray-core/main/distro/all"
    "golang.org/x/sys/unix"
)

var mu sync.Mutex
var instance *core.Instance

// Match the provider's configured address before duplicating its utun socket.
// Never assume that the first utun belongs to this extension.
func tunnelFD() (int, error) {
    interfaces, err := net.Interfaces()
    if err != nil { return -1, err }
    for _, iface := range interfaces {
        addresses, _ := iface.Addrs()
        for _, addr := range addresses {
            ip, _, err := net.ParseCIDR(addr.String())
            if err != nil || ip.String() != "198.18.0.1" { continue }
            for fd := 0; fd < 1024; fd++ {
                name, err := unix.GetsockoptString(fd, 2, 2) // SYSPROTO_CONTROL, UTUN_OPT_IFNAME
                if err == nil && name == iface.Name { return unix.Dup(fd) }
            }
        }
    }
    return -1, errors.New("tunnel interface unavailable")
}

func Start(config []byte) error {
    mu.Lock()
    defer mu.Unlock()
    if instance != nil { return errors.New("already running") }
    debug.SetMemoryLimit(28 << 20)
    debug.SetGCPercent(30)
    fd, err := tunnelFD()
    if err != nil { return err }
    defer unix.Close(fd) // Xray duplicates the descriptor during startup.
    if err = os.Setenv("xray.tun.fd", strconv.Itoa(fd)); err != nil {
        return err
    }
    defer os.Unsetenv("xray.tun.fd")
    running, err := core.StartInstance("json", config)
    if err != nil { return errors.New("engine startup failed") }
    instance = running
    return nil
}

func Stop() {
    mu.Lock()
    defer mu.Unlock()
    if instance != nil {
        instance.Close()
        instance = nil
    }
    debug.FreeOSMemory()
}
