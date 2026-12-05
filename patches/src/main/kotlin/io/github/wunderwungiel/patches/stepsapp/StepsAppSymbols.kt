package io.github.wunderwungiel.patches.stepsapp

/** Exact symbols reanalyzed for 6.19.1 (445); never used to match unknown builds. */
internal object StepsAppSymbols {
    private val types = mapOf(
        "La60;" to "Ln80;",
        "La93;" to "Llj3;",
        "Lb4k;" to "Lwol;",
        "Lbyi;" to "Lphk;",
        "Lc4h;" to "Lini;",
        "Lc7k;" to "Lbsl;",
        "Lcc5;" to "Lac5;",
        "Lco6;" to "Lub7;",
        "Ldri;" to "Llak;",
        "Le05;" to "Lhi5;",
        "Lffg;" to "Lgyh;",
        "Lfl3;" to "Luv3;",
        "Lfm9;" to "Lwha;",
        "Lfp6;" to "Lbd7;",
        "Lgm3;" to "Lhx3;",
        "Lh30;" to "Ll50;",
        "Lh5;" to "Ls5;",
        "Lh9j;" to "Ltsk;",
        "Lhge;" to "Lz61;",
        "Lihh;" to "Lbgl;",
        "Lik4;" to "Li25;",
        "Lix7;" to "Lk99;",
        "Liyi;" to "Ld2f;",
        "Lj1;" to "Ls1;",
        "Ljxf;" to "Lreh;",
        "Ll8j;" to "Lwrk;",
        "Lmc9;" to "Lq7a;",
        "Lmr2;" to "Ll13;",
        "Lnr5;" to "Lba6;",
        "Loe5;" to "Lyw5;",
        "Loi5;" to "Lb16;",
        "Loke;" to "Llyf;",
        "Lpi5;" to "Lc16;",
        "Lpni;" to "Lb7k;",
        "Lqg0;" to "Lhj0;",
        "Lqza;" to "Lryb;",
        "Lrrg;" to "Lq90;",
        "Lrud;" to "La9f;",
        "Lsza;" to "Ltyb;",
        "Ltch;" to "Lyvi;",
        "Ltni;" to "Le7k;",
        "Ltu7;" to "Lrm8;",
        "Lu0k;" to "Lill;",
        "Luni;" to "Lf7k;",
        "Lv1k;" to "Lkml;",
        "Lvni;" to "Lg7k;",
        "Lvu7;" to "Ltm8;",
        "Lw7i;" to "Loii;",
        "Lw80;" to "Lnb0;",
        "Lwjf;" to "Lf1h;",
        "Lwu7;" to "Lum8;",
        "Lwwg;" to "Lbgi;",
        "Lwxf;" to "Lefh;",
        "Lx6g;" to "Laqh;",
        "Lxu7;" to "Lvm8;",
        "Lxz3;" to "Lbf4;",
        "Lyva;" to "Lcvb;",
        "Lza5;" to "Lht5;",
    )
    private val members = mapOf(
        "Lcc5;->r()Lmr2;" to "Lac5;->G()Ll13;",
        "Ldri;->j2(Ljava/lang/Runnable;)V" to "Llak;->q2(Ljava/lang/Runnable;)V",
        "Lgm3;->a(Ljava/lang/String;)Ljava/lang/String;" to "Lhx3;->b(Ljava/lang/String;)Ljava/lang/String;",
        "Lhge;->N(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z" to "Lz61;->w(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)Z",
        "Lihh;->J(Ljava/lang/String;)V" to "Lbgl;->K(Ljava/lang/String;)V",
        "Lihh;->z()Lqg0;" to "Lbgl;->v()Lhj0;",
        "Liyi;->z(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V" to "Ld2f;->G(Landroid/content/BroadcastReceiver;Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;)V",
        "Ll8j;->e2()Z" to "Lwrk;->k2()Z",
        "Lmr2;->M(Lh5;Lh5;)V" to "Ll13;->L(Ls5;Ls5;)V",
        "Ltch;->f()V" to "Lyvi;->g()V",
        "Lv1k;->T(Lu0k;)V" to "Lkml;->S(Lill;)V",
        "Lv1k;->U0()Ldri;" to "Lkml;->d1()Llak;",
    )
    private val assets = mapOf(
        "5oZfXqRqEFAm0ANa" to "JKMElFevt0g3Xgp2",
        "7OCpVgWzXP8piqzK" to "TjRZ9qOV9zGTtvY8",
        "DvNCU9OemfPe17un" to "NRwiAdFpGP5mjzoE",
        "FfGLpMkQ4BfmJSRn" to "fHSs6kjPaLkIT7TH",
        "Hil0AkYOsrKf4IOS" to "7VhMpQqiQXCpWAyN",
        "KWwDw3qMT1ejUlmw" to "bv4XyOiy20ykuEV8",
        "LNRhSxqr6pgooQxb" to "NvLCsmSuJj2KEIv7",
        "NpmrQUxGEelUGioI" to "qHlmGkb91bRZTY02",
        "Opzz2AptyfeaAWOi" to "1jzyaLJhWFLpvngN",
        "RWxOsC7Q7gkDENB8" to "7I0gtkfo0fuy607f",
        "S5nBQLUa6ypgp5XG" to "YYIbKaK3zb2hQ0DG",
        "aEKORFP6HEfkov3f" to "UYPfJQpuASaHOFAC",
        "eYp6imCr1pTNPpIY" to "ugy49lI5j7IomecM",
        "iJBAVJe5NHsgA6Ju" to "LAVuUDmn5d31cDiF",
        "l4uKcgc1E2mBRWJ3" to "uSx1tT8zdDVAarR2",
        "pgmAIH43sMdSquUR" to "NVOYkn5D2qemiDqz",
        "rI9AOp2oiAT3xKm4" to "eNBWkSomu99One3b",
        "trLLkJYDWeObygLX" to "qoAHs7NIJNQQH8iu",
        "wjJNp11auAvOSIA9" to "cnB3XiQ4d5C32dC7",
        "xrtOhI0cKa0R7m33" to "Qh3W3k4QUoX4BS1u",
    )

    private val typeReference = Regex("L[^;\\s]+;")
    private val reference = Regex("L[^;\\s]+;(?:->[^\\s,]+)?")

    private fun rewrite(text: String): String = reference.replace(text) { match ->
        members[match.value] ?: typeReference.replace(match.value) { types[it.value] ?: it.value }
    }

    val sdkSpecs: List<SdkCallbacks.Spec> = SdkCallbacks.specs.map { spec ->
        val body = when (spec.type) {
            // Case 12 in the synthetic Function1 handles package-replacement cleanup.
            "Landroidx/glance/appwidget/MyPackageReplacedReceiver;" ->
                spec.body.replace("const/16 v1, 0x13", "const/16 v1, 0xc")
            else -> spec.body
        }
        spec.copy(type = rewrite(spec.type), parameters = spec.parameters.map(::rewrite),
            result = rewrite(spec.result), asset = assets.getValue(spec.asset), body = rewrite(body))
    }
}
