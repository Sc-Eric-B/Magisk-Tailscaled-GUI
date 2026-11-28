package top.cenmin.tailcontrol.core.shell

/** The installed module owns the daemon, socket, hosts and policy routing. */
object IntegratedModule {
    const val DIR = "/data/adb/modules/magisk-tailscaled"
    const val DATA = "/data/adb/tailscale-integrated"
    const val CLI = "/system/bin/sh $DIR/cli.sh"
    const val MANAGER = "nsenter -t 1 -m -- /system/bin/sh $DIR/manager.sh"
    const val GUARD = "[ -f $DIR/standalone ] && [ -f $DIR/manager.sh ] && [ -f $DIR/route-guard.sh ] && [ -x $DIR/bin/tailscale ] || { echo 'Install Tailscale Integrated v3.1.1 or later and grant this app root access.' >&2; exit 1; }"

    val start: String = """
        $GUARD
        [ ! -e $DIR/disable ] && [ ! -e $DIR/remove ] || { echo 'Enable the module in your root manager and reboot.' >&2; exit 1; }
        mkdir -p $DATA || exit 1
        if ! $MANAGER status 2>/dev/null | grep -q '^Manager running:'; then
          (umask 077; nohup $MANAGER run </dev/null >$DATA/gui-start.log 2>&1 &)
        fi
        n=0
        while [ "${'$'}n" -lt 20 ]; do
          if $MANAGER status 2>/dev/null | grep -q '^Daemon running:' && [ -S /data/adb/tailscale/tailscaled.sock ]; then exit 0; fi
          sleep 1
          n=${'$'}((n+1))
        done
        echo 'Module did not become ready; inspect manager and daemon logs.' >&2
        exit 1
    """.trimIndent()

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    /** Parse arguments, never shell syntax. DNS remains owned by the hosts bridge. */
    fun settingsArgs(raw: String): String {
        val words = mutableListOf<String>()
        val word = StringBuilder()
        var quote: Char? = null
        var escaped = false
        var started = false
        for (c in raw) {
            when {
                escaped -> { word.append(c); escaped = false; started = true }
                c == '\\' && quote != '\'' -> { escaped = true; started = true }
                quote != null -> if (c == quote) quote = null else word.append(c)
                c == '\'' || c == '"' -> { quote = c; started = true }
                c.isWhitespace() -> if (started) { words.add(word.toString()); word.clear(); started = false }
                else -> { word.append(c); started = true }
            }
        }
        require(quote == null && !escaped) { "参数引号不完整 / Unclosed argument quote" }
        if (started) words.add(word.toString())
        require(words.none { it == "--" || it == "--socket" || it.startsWith("--socket=") }) { "The module owns the CLI socket" }
        return (words.filterNot { it == "--accept-dns" || it.startsWith("--accept-dns=") } + "--accept-dns=false")
            .joinToString(" ", transform = ::quote)
    }
}
