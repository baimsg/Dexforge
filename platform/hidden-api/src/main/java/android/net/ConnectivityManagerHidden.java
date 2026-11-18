package android.net;

import android.os.Build;
import androidx.annotation.RequiresApi;

public class ConnectivityManagerHidden {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_DOZABLE = 1;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_STANDBY = 2;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_POWERSAVE = 3;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_RESTRICTED = 4;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_LOW_POWER_STANDBY = 5;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_LOCKDOWN_VPN = 6;

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    public static final int FIREWALL_CHAIN_BACKGROUND = 6;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_OEM_DENY_1 = 7;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_OEM_DENY_2 = 8;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_CHAIN_OEM_DENY_3 = 9;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_RULE_DEFAULT = 0;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_RULE_ALLOW = 1;

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public static final int FIREWALL_RULE_DENY = 2;
}
