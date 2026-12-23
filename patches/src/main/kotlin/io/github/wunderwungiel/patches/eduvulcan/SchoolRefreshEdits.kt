package io.github.wunderwungiel.patches.eduvulcan

/** School screen hooks linked with the shared refresh payload for build 1037. */
internal object SchoolRefreshEdits {
    val edits = listOf(
        refreshHook(
            "Attendance year portrait wrap return (0xbc6bc0)",
            "2afdee97e10300aaa0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9",
            "ee611b14",
        ),
        refreshHook(
            "Attendance year portrait wrap epilogue (0xbc6bc8)",
            "a0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8ef031daafd79c1a8" +
                "c0035fd656491b94c9ffff17fd79bfa9fd030faaef2100d1",
            "fa611b14",
        ),
        refreshHook(
            "Attendance week vacation wrapper (0xc0fc48)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b80dd4f297" +
                "a1035ff801b001b861bf4191212042f901f001b861e74091",
            "ff3c1a140dd4f297053d1a14",
        ),
        refreshHook(
            "Attendance week loaded wrapper (0xc106a8)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b875d1f297" +
                "a1835ff801b001b8a1035ef801f001b861e74091216840f9",
            "823a1a1475d1f297883a1a14",
        ),
        refreshHook(
            "Attendance week loading wrapper (0xc113ec)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f922f002b824cef297" +
                "a1835ff801b001b861bf4191212042f901f001b861e74091",
            "4c371a1424cef29752371a14",
        ),
        refreshHook(
            "Exams landscape selected-date return (0xc29248)",
            "64ff40f95536f397e10300aa7b00009461f7409121f041f9a0831ff874000094820080d2a0031ff8" +
                "02f000b8a1035ef8013001b8a3835ef86153419121a840f9",
            "94da1914",
        ),
        refreshHook(
            "Exams landscape screen allocation (0xc293a8)",
            "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8bbc4f397a0831ff8" +
                "d0c20091be835df8fe4100a9e10300aaa2035ff863534191",
            "32da1914",
        ),
        refreshHook(
            "School announcements context (0xc37c24)",
            "8100005461874091210840f90300001461874091210c40f9a0835ff8a1031ff89c8af397a0831ef8" +
                "b0035ff8de820091fe4100a9e10300aa62f74091426445f9",
            "3b9e1914",
        ),
        refreshHook(
            "School announcements allocation (0xc37c28)",
            "61874091210840f90300001461874091210c40f9a0835ff8a1031ff89c8af397a0831ef8b0035ff8" +
                "de820091fe4100a9e10300aa62f74091426445f963f74091",
            "409e1914",
        ),
        refreshHook(
            "School announcements child (0xc37c3c)",
            "a0835ff8a1031ff89c8af397a0831ef8b0035ff8de820091fe4100a9e10300aa62f74091426445f9" +
                "63f74091636845f964ef4091846045f9da77f39761f74091",
            "6a9e1914",
        ),
        refreshHook(
            "Account sync domain receiver (0xcf4d78)",
            "403f40f9008855f9504b40f91f00106b81000054625b409142b446f904501694a1035ff8a0831ef8" +
                "13edf197e10316aa420080d2a0031ef8f5a11694e20300aa",
            "e2a61614",
        ),
        refreshHook(
            "Account sync guarded reload (0xcf4e10)",
            "a1835ef8a2835df864f74091847c45f98359fa97e10300aaa1831ef8364d1694a1035ff808000094" +
                "e10300aaa1031ff8314d1694e00316aa8c4c1614c0901694",
            "c4a616142da71694",
        ),
        refreshHook(
            "Attendance month list physics (0xd673b8)",
            "b0835ef8f00100f9e10300aaa2835ff8a3035cf864774191840844f95c91f997a0035ff8ef031daa" +
                "fd79c1a8c0035fd659c714942fffff17824386d24240a0f2",
            "31e01414",
        ),
        refreshHook(
            "Exams portrait closure return (0xd6f070)",
            "020880d283b51494a3035ff861134191217443f9a0031df8020880d27db51494a3035ff861134191" +
                "217843f9a0031ff8020880d277b51494a0831cf843b2f897",
            "e9c21414",
        ),
        refreshHook(
            "Exams portrait cubit stash (0xd6f0d8)",
            "64134191847c43f9dbb0f897d7b0f897e30300aaa0035cf8a3831ff860b000b8e10316aa820080d2" +
                "21b91494e20300aaa0835ff8a2031ff840f000b870134191",
            "c1c21414",
        ),
        refreshHook(
            "Exams portrait screen allocation (0xd6f1c0)",
            "601f71f9207002b86057409100d445f920b002b860df409100a440f920f002b835adee97a0031ff8" +
                "d0820091be035ef8fe4100a9e10300aaa2835ff863134191",
            "8dc21414",
        ),
        refreshHook(
            "Homework landscape date return (0xd76d64)",
            "a9ffed97013041b821801c8b207040b800801c8ba1835ef8a0831ff8b0c9fa9761f7409121f041f9" +
                "a0031ef8a9c9fa97820080d2a0831df802f000b8a1835ff8",
            "87a31414",
        ),
        refreshHook(
            "Homework landscape screen allocation (0xd76ed4)",
            "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8f08dee97a0831ff8" +
                "d0c20091f00100f9e10300aaa2035ff86317419163a840f9",
            "25a31414",
        ),
        refreshHook(
            "Attendance month empty return (0xdc85c0)",
            "81000054600b419100a046f903000014600b419100a446f9a0831ff8bc1df997e10300aaa0835ff8" +
                "20b000b8c0c2009120f000b8e00301aaef031daafd79c1a8",
            "465b1314",
        ),
        refreshHook(
            "Attendance month empty wrap (0xdc85d8)",
            "a0831ff8bc1df997e10300aaa0835ff820b000b8c0c2009120f000b8e00301aaef031daafd79c1a8" +
                "c0035fd610000094a0831ff81f00166b2001005409000094",
            "4e5b1314",
        ),
        refreshHook(
            "Attendance month populated return (0xdc85f8)",
            "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394",
            "4d5b1314",
        ),
        refreshHook(
            "Attendance month populated wrap (0xdc8600)",
            "c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8ef031daafd79c1a8" +
                "c0035fd6c8421394d1ffff17ee431394822394d24241a0f2",
            "595b1314",
        ),
        refreshHook(
            "Attendance week landscape vacation alloc (0xdcf658)",
            "61af72f901331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "cc3e1314",
        ),
        refreshHook(
            "Attendance week landscape vacation return (0xdcf65c)",
            "01331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "d43e1314",
        ),
        refreshHook(
            "Attendance week landscape vacation wrap (0xdcf6b4)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd69b26139475ffff17fd79bfa9fd030faa06000094",
            "b93e1314",
        ),
        refreshHook(
            "Attendance week landscape loaded alloc (0xdd0634)",
            "61af72f90a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "f13a1314",
        ),
        refreshHook(
            "Attendance week landscape loaded return (0xdd0638)",
            "0a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "f93a1314",
        ),
        refreshHook(
            "Attendance week landscape loaded wrap (0xdd0690)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd6a42213946dffff17fd79bfa9fd030faaefa100d1",
            "de3a1314",
        ),
        refreshHook(
            "Attendance week landscape loading alloc (0xdd1938)",
            "61af72f9492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697a1835ff8" +
                "017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "4c361314",
        ),
        refreshHook(
            "Attendance week landscape loading return (0xdd193c)",
            "492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697a1835ff8017005b8" +
                "61f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "54361314",
        ),
        refreshHook(
            "Attendance week landscape loading wrap (0xdd1994)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8ef031daafd79c1a8" +
                "c0035fd6e31d139475ffff17fd79bfa9fd030faaef4100d1",
            "39361314",
        ),
        refreshHook(
            "Attendance year landscape empty return (0xdd6ea8)",
            "ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b84bcff697e10300aaa0835ef8" +
                "207005b863f76bf923b000b8c4c2009124f000b8243002b8",
            "47211314",
        ),
        refreshHook(
            "Attendance year landscape empty wrap (0xdd6f08)",
            "26f004b867df4091e7a440f9273005b860e7409100ac40f920b001b8e00301aaef031daafd79c1a8" +
                "c0035fd6a8835ff863f76bf9c4c20091651f71f966574091",
            "3d211314",
        ),
        refreshHook(
            "Attendance year landscape full return (0xdd7248)",
            "223002b86257409142e845f922b002b83ff002f8a2035ff822b000b87032f69761f76bf901b000b8" +
                "c1c2009101f000b8a1835ff8013002b8611f71f9017002b8",
            "72201314",
        ),
        refreshHook(
            "Attendance year landscape full wrap (0xdd7280)",
            "611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8ef031daafd79c1a8" +
                "c0035fd6a8071394bbfeff17822390d20240a0f2d5131314",
            "72201314",
        ),
        refreshHook(
            "Attendance year portrait empty alloc (0xdd7d60)",
            "001040f9203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497e10300aa" +
                "60bf419100ac42f920f000b8a0835ff820b000b8e00301aa",
            "cc1d1314",
        ),
        refreshHook(
            "Attendance year portrait empty return (0xdd7d64)",
            "203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497e10300aa60bf4191" +
                "00ac42f920f000b8a0835ff820b000b8e00301aaef031daa",
            "cf1d1314",
        ),
        refreshHook(
            "Attendance year portrait empty wrap (0xdd7d80)",
            "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aaef031daafd79c1a8" +
                "c0035fd6203001b8e30301aa61bf419121b042f9020880d2",
            "de1d1314",
        ),
        refreshHook(
            "Attendance year portrait list physics (0xdd7dc4)",
            "a0831ff8dccff797e10300aaa2835ff8a3035bf8a0831ff8641b41f9d9cef797a0835ff8ef031daa" +
                "fd79c1a8c0035fd6d6041394dcfeff1769234091299547f9",
            "a91d1314",
        ),
        refreshHook(
            "Grades diagnostic scroll physics (0xe19acc)",
            "611f71f9417002b86157409121d445f941b002b861df409121a440f941f002b861df4091216842f9" +
                "853af497e30300aa200080d2a3831ff8603001f860df4091",
            "d7171214",
        ),
        refreshHook(
            "Grades list screen allocation (0xe1d8c0)",
            "4000005474ff11941cb9f697e10300aaa2035ef8a0031ff8640741f9be12f79775f3eb97a0831ef8" +
                "b0835ff8de820091fe4100a9e10300aaa2035ff863ef4091",
            "21081214",
        ),
        refreshHook(
            "Grades list screen return (0xe1d8c4)",
            "74ff11941cb9f697e10300aaa2035ef8a0031ff8640741f9be12f79775f3eb97a0831ef8b0835ff8" +
                "de820091fe4100a9e10300aaa2035ff863ef409163b845f9",
            "24081214",
        ),
        refreshHook(
            "Homework portrait empty branch (0xe3443c)",
            "6057409100b845f920f000b860174191005841f9207001b8a0035ef820b000b8e00301aaef031daa" +
                "fd79c1a8c0035fd6614f419121b840f9020880d282a01194",
            "80ad1114",
        ),
        refreshHook(
            "Homework portrait populated branch (0xe34484)",
            "e10300aaa2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2" +
                "013001f861df4091216c42f901b001b8a1835ff801b000b8",
            "77ad1114",
        ),
        refreshHook(
            "Homework portrait wrap return (0xe34488)",
            "a2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2013001f8" +
                "61df4091216c42f901b001b8a1835ff801b000b8ef031daa",
            "81ad1114",
        ),
        refreshHook(
            "Notes tabs TabBarView return (0xe44864)",
            "203002b86057409100e845f920b002b83ff002f8a0835ff820b000b80e000094410080d201b000f8" +
                "1f3001f8a1035ff801f001b8ef031daafd79c1a8c0035fd6",
            "d26b1114",
        ),
        refreshHook(
            "Notes empty category scroll (0xe44b58)",
            "21801c8ba1031ff85b2cf797e10300aaa0035ff820b000b8c0c2009120f000b8e00301aa0f000014" +
                "e30301aa61534191210040f9020880d2bc5e1194a0831ff8",
            "946b1114",
        ),
        refreshHook(
            "Notes tab content return (0xe44b94)",
            "a0831ff8681cf697e10300aaa2835ff8a3835ef8a0831ff8641b41f9651bf697a0835ff8ef031daa" +
                "fd79c1a8c0035fd662511194d8ffff17fd79bfa9fd030faa",
            "8b6b1114",
        ),
        refreshHook(
            "Grades tabs NestedScrollView return (0xd76348)",
            "601f71f9207001b800106e1e20b001fc6257409142d445f9223002b89331f997e20300aa60f76bf9" +
                "a2031ff840f000b8c0c20091403001b8a3835ef861174191",
            "b0a41414",
        ),
        refreshHook(
            "Attendance week refresh return (0xf5f5d0)",
            "00010054d0c20091f00100f9a1835ff8e20300aa64034191844444f92de6f097e00316aaef031daa" +
                "fd79c1a8c0035fd6d3e60c94f0ffff17fd79bfa9fd030faa",
            "32fe0c14",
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
            "1dfe0c14",
        ),
        refreshHook(
            "Calendar reload span (0xd8e200)",
            "a0035ef8207000f8e20301aaa1835df846a7e797a1035ff8a2835df8e30300aa11000094e10300aa" +
                "a1031ff836e81394e00316aa91e71314c52b1494d0ffff17",
            "04471494",
        ),
        refreshHook(
            "Calendar reload phase (0xd8e204)",
            "207000f8e20301aaa1835df846a7e797a1035ff8a2835df8e30300aa11000094e10300aaa1031ff8" +
                "36e81394e00316aa91e71314c52b1494d0ffff17e0000036",
            "0e471414",
        ),
        refreshHook(
            "Calendar reload completion (0xd8e210)",
            "46a7e797a1035ff8a2835df8e30300aa11000094e10300aaa1031ff836e81394e00316aa91e71314" +
                "c52b1494d0ffff17e000003609f05ff8297d4cd371e982d2",
            "1b471414",
        ),
        refreshHook(
            "Calendar sync marker (0xd9072c)",
            "a3031ef8e30302aaa1031ff8a2831ef8502740f9ff0110eba9070054610080d2d52e1494e20300aa" +
                "a1035ff8a2831df841f000b8a3835ef8433001b8a5035ef8",
            "e73d1494",
        ),
        refreshHook(
            "Calendar sync options (0xd907b0)",
            "a3835ef8a5035ef822000094e10300aaa1031ff8d0de1394a0031ff840b9eb97a3835df861134191" +
                "21e045f9a0831ef8020880d2a72f1494a3835df861134191",
            "cd3d1414",
        ),
        refreshHook(
            "Calendar blocking sync (0xd9080c)",
            "6413419184e845f932b8eb97b0835ef8f00100f9a1035ff864334091840847f919b3f097e00316aa" +
                "11de131445221494c3ffff17fd79bfa9fd030faaef0102d1",
            "c43d1494",
        ),
        refreshHook(
            "Calendar sync result (0xd90810)",
            "84e845f932b8eb97b0835ef8f00100f9a1035ff864334091840847f919b3f097e00316aa11de1314" +
                "45221494c3ffff17fd79bfa9fd030faaef0102d1b6831ff8",
            "ca3d1414",
        ),
        refreshHook(
            "Calendar grid physics (0xe6ef1c)",
            "22b000b841d3f397e20300aa60f76bf9a2031ff840b000b8c0c2009140f000b860eb4091004845f9" +
                "40f001b8a0835ff8403002b8601f71f9407002b860574091",
            "60e7409100ac40f9",
        ),
        refreshHook(
            "Calendar indicator entry (0xe6ef58)",
            "6057409100d445f940b002b860df409100a440f940f002b861df4091216842f91fbaf297a1035ef8" +
                "013001f861f34091216846f901b001b8a1035ff801b000b8",
            "69c31014",
        ),
        refreshHook(
            "Calendar indicator return (0xe6ef5c)",
            "00d445f940b002b860df409100a440f940f002b861df4091216842f91fbaf297a1035ef8013001f8" +
                "61f34091216846f901b001b8a1035ff801b000b8ef031daa",
            "6cc31014",
        ),
    )
}
