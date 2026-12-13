package git.imnathanzero.royalerecomp

import java.util.Locale

/**
 * English-only UI string formatting helpers.
 */
object Lang {
    fun device(): String = "en"

    fun f(english: String, vararg args: Any?): String =
        String.format(Locale.US, english, *args)
}
