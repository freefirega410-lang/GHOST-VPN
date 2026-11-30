package com.gjost.vpn;

import android.net.VpnService;

/**
 * VPN service entry point.
 * A tunnel must not be established until a real proxy engine is connected
 * and its traffic forwarding path has been implemented and tested.
 */
public class GhostVpnService extends VpnService {
}
