package io.github.wunderwungiel.patches.stepsapp

/** Exact symbols reanalyzed for 6.16.0 (441); never used to match unknown builds. */
internal object StepsAppSymbols {
    private val types = mapOf(
        "La60;" to "Lq70;",
        "La93;" to "Lle3;",
        "Lb4k;" to "Lotk;",
        "Lbyi;" to "Lpmj;",
        "Lc4h;" to "Ljsh;",
        "Lc7k;" to "Lswk;",
        "Lcc5;" to "Lcac;",
        "Lco6;" to "Ln17;",
        "Ldri;" to "Llfj;",
        "Le05;" to "Lfa5;",
        "Lffg;" to "Lt3h;",
        "Lfl3;" to "Lvq3;",
        "Lfm9;" to "Lc4a;",
        "Lfp6;" to "Lu27;",
        "Lgm3;" to "Las3;",
        "Lh30;" to "Lm40;",
        "Lh5;" to "Lr5;",
        "Lh9j;" to "Ltxj;",
        "Lhge;" to "Laq0;",
        "Lihh;" to "Lxkk;",
        "Lik4;" to "Leu4;",
        "Lix7;" to "Lrc8;",
        "Liyi;" to "Ljk8;",
        "Lj1;" to "Ls1;",
        "Ljxf;" to "Lulg;",
        "Ll8j;" to "Lwwj;",
        "Lmc9;" to "Lxt9;",
        "Lmr2;" to "Lew2;",
        "Lnr5;" to "Ls16;",
        "Loe5;" to "Loo5;",
        "Loi5;" to "Lps5;",
        "Loke;" to "Lj7f;",
        "Lpi5;" to "Lqs5;",
        "Lpni;" to "Lbcj;",
        "Lqg0;" to "Lfi0;",
        "Lqza;" to "Lvib;",
        "Lrrg;" to "Lk97;",
        "Lrud;" to "Lkge;",
        "Lsza;" to "Lxib;",
        "Ltch;" to "Lc1i;",
        "Ltni;" to "Lecj;",
        "Ltu7;" to "Lbb8;",
        "Lu0k;" to "Leqk;",
        "Luni;" to "Lfcj;",
        "Lv1k;" to "Lgrk;",
        "Lvni;" to "Lgcj;",
        "Lvu7;" to "Ldb8;",
        "Lw7i;" to "Lzdi;",
        "Lw80;" to "Lla0;",
        "Lwjf;" to "Lw7g;",
        "Lwu7;" to "Leb8;",
        "Lwwg;" to "Lelh;",
        "Lwxf;" to "Lhmg;",
        "Lx6g;" to "Lmvg;",
        "Lxu7;" to "Lfb8;",
        "Lxz3;" to "La74;",
        "Lyva;" to "Lcfb;",
        "Lza5;" to "Lal5;",
    )
    private val members = mapOf(
        "Lcc5;->r()Lmr2;" to "Lcac;->p()Lew2;",
        "Lhge;->N(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z" to "Laq0;->R(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z",
        "Lihh;->J(Ljava/lang/String;)V" to "Lxkk;->L(Ljava/lang/String;)V",
        "Lihh;->z()Lqg0;" to "Lxkk;->o()Lfi0;",
        "Liyi;->z(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V" to "Ljk8;->i0(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V",
        "Ltch;->f()V" to "Lc1i;->g()V",
    )
    private val assets = mapOf(
        "5oZfXqRqEFAm0ANa" to "hMqcN3AcBHQYc0yS",
        "7OCpVgWzXP8piqzK" to "44V1bCBJHoLWoRd0",
        "DvNCU9OemfPe17un" to "V7dXlx2ripHdMsGv",
        "FfGLpMkQ4BfmJSRn" to "mJo4byZhzNeT3Tzn",
        "Hil0AkYOsrKf4IOS" to "gQOxwYjOayYnxqT3",
        "KWwDw3qMT1ejUlmw" to "vCswifJAedtBIVEe",
        "LNRhSxqr6pgooQxb" to "faqt3T4BiBnNRnfT",
        "NpmrQUxGEelUGioI" to "IOEB9IAjwGFj3QOp",
        "Opzz2AptyfeaAWOi" to "9rj8HrqtMMsmJtJ7",
        "RWxOsC7Q7gkDENB8" to "c8ewZ91uKSNRRaP7",
        "S5nBQLUa6ypgp5XG" to "k1lFSaVBRdhzRFjw",
        "aEKORFP6HEfkov3f" to "c8o8DT7qEzjvoFNg",
        "eYp6imCr1pTNPpIY" to "m8aS2yl40FRi3txT",
        "iJBAVJe5NHsgA6Ju" to "D5zcA5GpRrMLlsva",
        "l4uKcgc1E2mBRWJ3" to "TfH0Gm5RKh97J5F8",
        "pgmAIH43sMdSquUR" to "rRpfIqfyXoDgsd4i",
        "rI9AOp2oiAT3xKm4" to "eFpeBjE2EQYlpB0w",
        "trLLkJYDWeObygLX" to "KnzNrMrYq2mG9Ytp",
        "wjJNp11auAvOSIA9" to "HBwkFkVvRvI9d75O",
        "xrtOhI0cKa0R7m33" to "nAdrxMzbyvvSILM2",
    )

    private val typeReference = Regex("L[^;\\s]+;")
    private val reference = Regex("L[^;\\s]+;(?:->[^\\s,]+)?")

    private fun rewrite(text: String): String = reference.replace(text) { match ->
        members[match.value] ?: typeReference.replace(match.value) { types[it.value] ?: it.value }
    }

    val sdkSpecs: List<SdkCallbacks.Spec> = SdkCallbacks.specs.map { spec ->
        val body = when (spec.type) {
            // These synthetic classes changed their switch discriminators in this build.
            "Lw80;" -> spec.body.replace("const/16 v2, 0xb", "const/16 v2, 0xc")
            // The cleanup lambda is the default branch after packed cases 0 through 28.
            "Landroidx/glance/appwidget/MyPackageReplacedReceiver;" ->
                spec.body.replace("const/16 v1, 0x13", "const/16 v1, 0x1d")
            else -> spec.body
        }
        spec.copy(type = rewrite(spec.type), parameters = spec.parameters.map(::rewrite),
            result = rewrite(spec.result), asset = assets.getValue(spec.asset), body = rewrite(body))
    }
}
