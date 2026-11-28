package top.cenmin.tailcontrol.core.shell

import org.junit.Assert.*
import org.junit.Test
import top.cenmin.tailcontrol.core.model.TailscaleSettings

class IntegratedModuleTest {
    @Test fun savedDnsPreferenceCannotEnableDnsTakeover() {
        val args = IntegratedModule.settingsArgs(TailscaleSettings(acceptDns = true).toCliArgs())
        assertFalse(args.contains("--accept-dns=true"))
        assertTrue(args.endsWith("'--accept-dns=false'"))
    }

    @Test fun customDnsFlagCannotOverridePolicy() {
        assertEquals("'--hostname=phone' '--accept-dns=false'", IntegratedModule.settingsArgs("--accept-dns=true --hostname=phone --accept-dns"))
    }

    @Test fun quotedNamesAndEmptyValuesSurviveParsing() {
        val args = IntegratedModule.settingsArgs(TailscaleSettings(customName = "phone's test", exitNode = "").toCliArgs())
        assertTrue(args.contains("'--hostname=phone'\\''s test'"))
        assertTrue(args.contains("'--exit-node='"))
    }

    @Test fun shellOperatorsAreOnlyLiteralArguments() {
        assertEquals("'--hostname=$(id);' 'touch' '/tmp/no' '--accept-dns=false'", IntegratedModule.settingsArgs("--hostname=\$(id); touch /tmp/no"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectUnclosedQuote() { IntegratedModule.settingsArgs("--hostname='oops") }

    @Test(expected = IllegalArgumentException::class)
    fun rejectSocketOverride() { IntegratedModule.settingsArgs("--socket=/tmp/wrong") }

    @Test(expected = IllegalArgumentException::class)
    fun rejectEndOfOptionsThatWouldHideDnsPolicy() { IntegratedModule.settingsArgs("-- --accept-dns=true") }

    @Test fun lifecycleUsesModuleManagerInInitNamespace() {
        assertTrue(IntegratedModule.MANAGER.startsWith("nsenter -t 1 -m --"))
        assertTrue(IntegratedModule.start.contains("nohup ${IntegratedModule.MANAGER} run"))
        assertTrue(IntegratedModule.start.contains("/disable"))
        assertTrue(IntegratedModule.start.contains("/remove"))
        assertFalse(IntegratedModule.start.contains("tailscaled.service"))
        assertFalse(IntegratedModule.start.contains("pkill"))
    }
}
