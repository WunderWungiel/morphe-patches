package io.github.wunderwungiel.patches.eduvulcan

/** School screen hooks linked with the shared refresh payload for build 1037. */
internal object SchoolRefreshEdits {
    val edits = listOf(
        refreshHook(
            "Attendance year portrait wrap return (0xbc6bc0)",
            "2afdee97e10300aaa0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9",
            "d9611b14",
        ),
        refreshHook(
            "Attendance year portrait wrap epilogue (0xbc6bc8)",
            "a0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8ef031daafd79c1a8" +
                "c0035fd656491b94c9ffff17fd79bfa9fd030faaef2100d1",
            "e5611b14",
        ),
        refreshHook(
            "Attendance week vacation wrapper (0xc0fc48)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b80dd4f297" +
                "a1035ff801b001b861bf4191212042f901f001b861e74091",
            "ea3c1a140dd4f297f03c1a14",
        ),
        refreshHook(
            "Attendance week loaded wrapper (0xc106a8)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b875d1f297" +
                "a1835ff801b001b8a1035ef801f001b861e74091216840f9",
            "6d3a1a1475d1f297733a1a14",
        ),
        refreshHook(
            "Attendance week loading wrapper (0xc113ec)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b824cef297" +
                "a1835ff801b001b861bf4191212042f901f001b861e74091",
            "37371a1424cef2973d371a14",
        ),
        refreshHook(
            "Exams landscape selected-date return (0xc29248)",
            "64ff40f95536f397e10300aa7b00009461f7409121f041f9a0831ff874000094820080d2a0031ff8" +
                "02f000b8a1035ef8013001b8a3835ef86153419121a840f9",
            "7fda1914",
        ),
        refreshHook(
            "Exams landscape screen allocation (0xc293a8)",
            "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8bbc4f397a0831ff8" +
                "d0c20091be835df8fe4100a9e10300aaa2035ff863534191",
            "1dda1914",
        ),
        refreshHook(
            "School announcements context (0xc37c24)",
            "8100005461874091210840f90300001461874091210c40f9a0835ff8a1031ff89c8af397a0831ef8" +
                "b0035ff8de820091fe4100a9e10300aa62f74091426445f9",
            "269e1914",
        ),
        refreshHook(
            "School announcements allocation (0xc37c28)",
            "61874091210840f90300001461874091210c40f9a0835ff8a1031ff89c8af397a0831ef8b0035ff8" +
                "de820091fe4100a9e10300aa62f74091426445f963f74091",
            "2b9e1914",
        ),
        refreshHook(
            "School announcements child (0xc37c3c)",
            "a0835ff8a1031ff89c8af397a0831ef8b0035ff8de820091fe4100a9e10300aa62f74091426445f9" +
                "63f74091636845f964ef4091846045f9da77f39761f74091",
            "559e1914",
        ),
        refreshHook(
            "Account sync domain receiver (0xcf4d78)",
            "403f40f9008855f9504b40f91f00106b81000054625b409142b446f904501694a1035ff8a0831ef8" +
                "13edf197e10316aa420080d2a0031ef8f5a11694e20300aa",
            "d9a61614",
        ),
        refreshHook(
            "Account sync guarded reload (0xcf4e10)",
            "a1835ef8a2835df864f74091847c45f98359fa97e10300aaa1831ef8364d1694a1035ff808000094" +
                "e10300aaa1031ff8314d1694e00316aa8c4c1614c0901694",
            "bba6161424a71694",
        ),
        refreshHook(
            "Attendance month list physics (0xd673b8)",
            "b0835ef8f00100f9e10300aaa2835ff8a3035cf864774191840844f95c91f997a0035ff8ef031daa" +
                "fd79c1a8c0035fd659c714942fffff17824386d24240a0f2",
            "1ce01414",
        ),
        refreshHook(
            "Exams portrait closure return (0xd6f070)",
            "020880d283b51494a3035ff861134191217443f9a0031df8020880d27db51494a3035ff861134191" +
                "217843f9a0031ff8020880d277b51494a0831cf843b2f897",
            "d4c21414",
        ),
        refreshHook(
            "Exams portrait cubit stash (0xd6f0d8)",
            "64134191847c43f9dbb0f897d7b0f897e30300aaa0035cf8a3831ff860b000b8e10316aa820080d2" +
                "21b91494e20300aaa0835ff8a2031ff840f000b870134191",
            "acc21414",
        ),
        refreshHook(
            "Exams portrait screen allocation (0xd6f1c0)",
            "601f71f9207002b86057409100d445f920b002b860df409100a440f920f002b835adee97a0031ff8" +
                "d0820091be035ef8fe4100a9e10300aaa2835ff863134191",
            "78c21414",
        ),
        refreshHook(
            "Homework landscape date return (0xd76d64)",
            "a9ffed97013041b821801c8b207040b800801c8ba1835ef8a0831ff8b0c9fa9761f7409121f041f9" +
                "a0031ef8a9c9fa97820080d2a0831df802f000b8a1835ff8",
            "72a31414",
        ),
        refreshHook(
            "Homework landscape screen allocation (0xd76ed4)",
            "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8f08dee97a0831ff8" +
                "d0c20091f00100f9e10300aaa2035ff86317419163a840f9",
            "10a31414",
        ),
        refreshHook(
            "Attendance month empty return (0xdc85c0)",
            "81000054600b419100a046f903000014600b419100a446f9a0831ff8bc1df997e10300aaa0835ff8" +
                "20b000b8c0c2009120f000b8e00301aaef031daafd79c1a8",
            "315b1314",
        ),
        refreshHook(
            "Attendance month empty wrap (0xdc85d8)",
            "a0831ff8bc1df997e10300aaa0835ff820b000b8c0c2009120f000b8e00301aaef031daafd79c1a8" +
                "c0035fd610000094a0831ff81f00166b2001005409000094",
            "395b1314",
        ),
        refreshHook(
            "Attendance month populated return (0xdc85f8)",
            "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394",
            "385b1314",
        ),
        refreshHook(
            "Attendance month populated wrap (0xdc8600)",
            "c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8ef031daafd79c1a8" +
                "c0035fd6c8421394d1ffff17ee431394822394d24241a0f2",
            "445b1314",
        ),
        refreshHook(
            "Attendance week landscape vacation alloc (0xdcf658)",
            "61af72f901331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "b73e1314",
        ),
        refreshHook(
            "Attendance week landscape vacation return (0xdcf65c)",
            "01331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "bf3e1314",
        ),
        refreshHook(
            "Attendance week landscape vacation wrap (0xdcf6b4)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd69b26139475ffff17fd79bfa9fd030faa06000094",
            "a43e1314",
        ),
        refreshHook(
            "Attendance week landscape loaded alloc (0xdd0634)",
            "61af72f90a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "dc3a1314",
        ),
        refreshHook(
            "Attendance week landscape loaded return (0xdd0638)",
            "0a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "e43a1314",
        ),
        refreshHook(
            "Attendance week landscape loaded wrap (0xdd0690)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd6a42213946dffff17fd79bfa9fd030faaefa100d1",
            "c93a1314",
        ),
        refreshHook(
            "Attendance week landscape loading alloc (0xdd1938)",
            "61af72f9492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "37361314",
        ),
        refreshHook(
            "Attendance week landscape loading return (0xdd193c)",
            "492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "3f361314",
        ),
        refreshHook(
            "Attendance week landscape loading wrap (0xdd1994)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd6e31d139475ffff17fd79bfa9fd030faaef4100d1",
            "24361314",
        ),
        refreshHook(
            "Attendance year landscape empty return (0xdd6ea8)",
            "ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b84bcff697e10300aaa0835ef8" +
                "207005b863f76bf923b000b8c4c2009124f000b8243002b8",
            "32211314",
        ),
        refreshHook(
            "Attendance year landscape empty wrap (0xdd6f08)",
            "26f004b867df4091e7a440f9273005b860e7409100ac40f920b001b8e00301aaef031daafd79c1a8" +
                "c0035fd6a8835ff863f76bf9c4c20091651f71f966574091",
            "28211314",
        ),
        refreshHook(
            "Attendance year landscape full return (0xdd7248)",
            "223002b86257409142e845f922b002b83ff002f8a2035ff822b000b87032f69761f76bf901b000b8" +
                "c1c2009101f000b8a1835ff8013002b8611f71f9017002b8",
            "5d201314",
        ),
        refreshHook(
            "Attendance year landscape full wrap (0xdd7280)",
            "611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8ef031daafd79c1a8" +
                "c0035fd6a8071394bbfeff17822390d20240a0f2d5131314",
            "5d201314",
        ),
        refreshHook(
            "Attendance year portrait empty alloc (0xdd7d60)",
            "001040f9203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497e10300aa" +
                "60bf419100ac42f920f000b8a0835ff820b000b8e00301aa",
            "b71d1314",
        ),
        refreshHook(
            "Attendance year portrait empty return (0xdd7d64)",
            "203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497e10300aa60bf4191" +
                "00ac42f920f000b8a0835ff820b000b8e00301aaef031daa",
            "ba1d1314",
        ),
        refreshHook(
            "Attendance year portrait empty wrap (0xdd7d80)",
            "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aaef031daafd79c1a8" +
                "c0035fd6203001b8e30301aa61bf419121b042f9020880d2",
            "c91d1314",
        ),
        refreshHook(
            "Attendance year portrait list physics (0xdd7dc4)",
            "a0831ff8dccff797e10300aaa2835ff8a3035bf8a0831ff8641b41f9d9cef797a0835ff8ef031daa" +
                "fd79c1a8c0035fd6d6041394dcfeff1769234091299547f9",
            "941d1314",
        ),
        refreshHook(
            "Grades diagnostic scroll physics (0xe19acc)",
            "611f71f9417002b86157409121d445f941b002b861df409121a440f941f002b861df4091216842f9" +
                "853af497e30300aa200080d2a3831ff8603001f860df4091",
            "c2171214",
        ),
        refreshHook(
            "Grades list screen allocation (0xe1d8c0)",
            "4000005474ff11941cb9f697e10300aaa2035ef8a0031ff8640741f9be12f79775f3eb97a0831ef8" +
                "b0835ff8de820091fe4100a9e10300aaa2035ff863ef4091",
            "0c081214",
        ),
        refreshHook(
            "Grades list screen return (0xe1d8c4)",
            "74ff11941cb9f697e10300aaa2035ef8a0031ff8640741f9be12f79775f3eb97a0831ef8b0835ff8" +
                "de820091fe4100a9e10300aaa2035ff863ef409163b845f9",
            "0f081214",
        ),
        refreshHook(
            "Homework portrait empty branch (0xe3443c)",
            "6057409100b845f920f000b860174191005841f9207001b8a0035ef820b000b8e00301aaef031daa" +
                "fd79c1a8c0035fd6614f419121b840f9020880d282a01194",
            "6bad1114",
        ),
        refreshHook(
            "Homework portrait populated branch (0xe34484)",
            "e10300aaa2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2" +
                "013001f861df4091216c42f901b001b8a1835ff801b000b8",
            "62ad1114",
        ),
        refreshHook(
            "Homework portrait wrap return (0xe34488)",
            "a2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2013001f8" +
                "61df4091216c42f901b001b8a1835ff801b000b8ef031daa",
            "6cad1114",
        ),
        refreshHook(
            "Notes tabs TabBarView return (0xe44864)",
            "203002b86057409100e845f920b002b83ff002f8a0835ff820b000b80e000094410080d201b000f8" +
                "1f3001f8a1035ff801f001b8ef031daafd79c1a8c0035fd6",
            "bd6b1114",
        ),
        refreshHook(
            "Notes empty category scroll (0xe44b58)",
            "21801c8ba1031ff85b2cf797e10300aaa0035ff820b000b8c0c2009120f000b8e00301aa0f000014" +
                "e30301aa61534191210040f9020880d2bc5e1194a0831ff8",
            "7f6b1114",
        ),
        refreshHook(
            "Notes tab content return (0xe44b94)",
            "a0831ff8681cf697e10300aaa2835ff8a3835ef8a0831ff8641b41f9651bf697a0835ff8ef031daa" +
                "fd79c1a8c0035fd662511194d8ffff17fd79bfa9fd030faa",
            "766b1114",
        ),
        refreshHook(
            "Grades tabs NestedScrollView return (0xd76348)",
            "601f71f9207001b800106e1e20b001fc6257409142d445f9223002b89331f997e20300aa60f76bf9" +
                "a2031ff840f000b8c0c20091403001b8a3835ef861174191",
            "9ba41414",
        ),
        refreshHook(
            "Attendance week refresh return (0xf5f5d0)",
            "00010054d0c20091f00100f9a1835ff8e20300aa64034191844444f92de6f097e00316aaef031daa" +
                "fd79c1a8c0035fd6d3e60c94f0ffff17fd79bfa9fd030faa",
            "21fe0c14",
        ),
        refreshHook(
            "Attendance year refresh domain branch (0xf5f618)",
            "a1831ff8502740f9ff0110eb8901005461c77df90cbde197703b7df91f00106b61000054a1835ff8" +
                "c497f197e00316aaef031daafd79c1a8c0035fd6bee60c94",
            "e1010054",
        ),
        refreshHook(
            "Attendance year refresh return (0xf5f624)",
            "8901005461c77df90cbde197703b7df91f00106b61000054a1835ff8c497f197e00316aaef031daa" +
                "fd79c1a8c0035fd6bee60c94f4ffff17fd79bfa9fd030faa",
            "0cfe0c14",
        ),
    )
}
