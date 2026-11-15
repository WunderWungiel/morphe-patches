package io.github.wunderwungiel.patches.stepsapp

/** Exact symbols reanalyzed for 6.15.0 (440); never used to match unknown builds. */
internal object StepsAppSymbols {
    private val types = mapOf(
        "La60;" to "Lk70;",
        "La93;" to "Lud3;",
        "Lb4k;" to "Luqk;",
        "Lbyi;" to "Lvjj;",
        "Lc4h;" to "Lqph;",
        "Lc7k;" to "Lytk;",
        "Lcc5;" to "Lx7c;",
        "Lco6;" to "Ld07;",
        "Ldri;" to "Lrcj;",
        "Le05;" to "Ln95;",
        "Lffg;" to "Ly0h;",
        "Lfl3;" to "Lbq3;",
        "Lfm9;" to "Lj2a;",
        "Lfp6;" to "Ll17;",
        "Lgm3;" to "Lhr3;",
        "Lh30;" to "Lh40;",
        "Lh5;" to "Li5;",
        "Lh9j;" to "Lavj;",
        "Lhge;" to "Led6;",
        "Lihh;" to "Ldik;",
        "Lik4;" to "Llt4;",
        "Lix7;" to "Lvi9;",
        "Liyi;" to "Loyb;",
        "Ljxf;" to "Lvig;",
        "Ll8j;" to "Lduj;",
        "Lmc9;" to "Lfs9;",
        "Lmr2;" to "Lzv2;",
        "Lnr5;" to "Lv06;",
        "Loe5;" to "Lrn5;",
        "Loi5;" to "Lsr5;",
        "Loke;" to "Li5f;",
        "Lpi5;" to "Ltr5;",
        "Lpni;" to "Lh9j;",
        "Lqg0;" to "Lxh0;",
        "Lqza;" to "Lygb;",
        "Lrrg;" to "La87;",
        "Lrud;" to "Lwde;",
        "Lsza;" to "Lahb;",
        "Ltch;" to "Leyh;",
        "Ltni;" to "Lk9j;",
        "Ltu7;" to "Lk98;",
        "Lu0k;" to "Lknk;",
        "Luni;" to "Ll9j;",
        "Lv1k;" to "Lmok;",
        "Lvni;" to "Lm9j;",
        "Lvu7;" to "Lm98;",
        "Lw7i;" to "Ldbi;",
        "Lw80;" to "Lfa0;",
        "Lwjf;" to "Lb5g;",
        "Lwu7;" to "Ln98;",
        "Lwwg;" to "Ljih;",
        "Lwxf;" to "Ljjg;",
        "Lx6g;" to "Lrsg;",
        "Lxu7;" to "Lo98;",
        "Lxz3;" to "Ld64;",
        "Lyva;" to "Lgdb;",
        "Lza5;" to "Lek5;",
    )
    private val members = mapOf(
        "Lcc5;->r()Lmr2;" to "Lx7c;->p()Lzv2;",
        "Lhge;->N(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z" to "Led6;->t0(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z",
        "Lihh;->J(Ljava/lang/String;)V" to "Ldik;->L(Ljava/lang/String;)V",
        "Lihh;->z()Lqg0;" to "Ldik;->o()Lxh0;",
        "Liyi;->z(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V" to "Loyb;->u(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V",
        "Ltch;->f()V" to "Leyh;->g()V",
    )
    private val assets = mapOf(
        "5oZfXqRqEFAm0ANa" to "nTxrLvPgfJsStpRZ",
        "7OCpVgWzXP8piqzK" to "CSYNguMperw27haP",
        "DvNCU9OemfPe17un" to "8Qlm0njTo2uFbhJl",
        "FfGLpMkQ4BfmJSRn" to "CgfeGogbzV2iuQtD",
        "Hil0AkYOsrKf4IOS" to "eB9TLwuQGOiqPsan",
        "KWwDw3qMT1ejUlmw" to "5SCKrSgnl4sLL7Xn",
        "LNRhSxqr6pgooQxb" to "d3KsIpdjgnyPIH9T",
        "NpmrQUxGEelUGioI" to "Nb5NTTBVsvhjom3J",
        "Opzz2AptyfeaAWOi" to "z0Whun4ObBhnFr2D",
        "RWxOsC7Q7gkDENB8" to "D3JNOvIg9P0aSdED",
        "S5nBQLUa6ypgp5XG" to "Fak4C3lmqYE2MZ5G",
        "aEKORFP6HEfkov3f" to "pW1NGpwbBb2h7lcO",
        "eYp6imCr1pTNPpIY" to "lP56iKhLMitMpMWw",
        "iJBAVJe5NHsgA6Ju" to "8F51cq2wcrmcyNGC",
        "l4uKcgc1E2mBRWJ3" to "wK0R5utEyAjodp9y",
        "pgmAIH43sMdSquUR" to "mIZrX8ZIRxKAMUNd",
        "rI9AOp2oiAT3xKm4" to "imKlNpsp0aZMvGPI",
        "trLLkJYDWeObygLX" to "rGAk5mmFi2EybXxs",
        "wjJNp11auAvOSIA9" to "rKwwAZGFyWIE5ULm",
        "xrtOhI0cKa0R7m33" to "ANBubmyDPTzWfaW2",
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
            "Landroidx/glance/appwidget/MyPackageReplacedReceiver;" ->
                spec.body.replace("const/16 v1, 0x13", "const/16 v1, 0x0")
            else -> spec.body
        }
        spec.copy(type = rewrite(spec.type), parameters = spec.parameters.map(::rewrite),
            result = rewrite(spec.result), asset = assets.getValue(spec.asset), body = rewrite(body))
    }
}
