package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.BuilderInstruction
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.*
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableTypeReference

/**
 * The approach and the places to hook come from https://github.com/heval99/Heval-Morphe-Patches
 * (GPL-3.0, commit df4d1e3); rewritten for this build on 2026-12-24.
 */
internal object WeatherEdits {
    const val fetchType = "Lb/CWWN6frHEOdIZDQmLGvckqeI2U4;"
    const val fetchMethod = "L9Z5UBTfh8XASMAYBb"
    const val longPressType = "Lb/Z29GGbIEgH7Yhn;"
    const val longPressMethod = "P9p5AxJ3FxZQKGi0qHrmyhh"
    private const val OBJECT = "Ljava/lang/Object;"
    private const val STRING = "Ljava/lang/String;"
    private const val REPOSITORY = "Lb/XlPTITgbwjnDuHSiOmHz;"
    private const val LOCATION = "Lb/cbbAruamq61bU3V5fNozPYOCM4;"
    private const val RUNTIME = "Lio/github/wunderwungiel/patches/niagara/runtime"
    private val stepField = ImmutableFieldReference(fetchType, "boeTf5efvYWxGpxrqPEU08pF", "I")
    private val locationField = ImmutableFieldReference(fetchType, "Oi8EEimW6PCnY9wobOiEmnRL", OBJECT)
    private val languageField = ImmutableFieldReference(fetchType, "y7v4Ys7AhaKe", OBJECT)
    private val latitudeField = ImmutableFieldReference(LOCATION, "QkO0iYBXnHfGs", "F")
    private val longitudeField = ImmutableFieldReference(LOCATION, "C07CQRD69zoXzbLCDIVboCy", "F")

    /**
     * On the fetch coroutine's first step, asks Open-Meteo before Niagara checks for an account. An answer
     * takes the place of the server's body, so Niagara parses, caches and reports errors as usual.
     */
    fun useOpenMeteo(lookup: (String) -> MutableClass) {
        val body = body(lookup, fetchType, fetchMethod, listOf(OBJECT))
        val code = body.instructions.toList()
        // The fetch case starts by loading the repository into v0, with `this` in v7.
        val start = code.indexOfFirst { it.isAt(Opcode.CHECK_CAST, 0, REPOSITORY) } + 1
        // The server's body is in v1 when the current time is taken for the store call.
        val store = code.indexOfFirst {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.reference().startsWith("$REPOSITORY->") &&
                it.reference().contains("(${STRING}J)")
        }
        val clock = store - 2
        val expected = start > 0 && clock > start &&
            code[start + 1].let { it.isAt(Opcode.IGET, 2, stepField.toString()) && (it as TwoRegisterInstruction).registerB == 7 } &&
            code[clock - 1].isAt(Opcode.CHECK_CAST, 1, STRING) &&
            code[clock].reference() == "Ljava/lang/System;->currentTimeMillis()J" &&
            code[store].registers() == listOf(0, 1, 3, 4) &&
            listOf(latitudeField, longitudeField).all { field -> code.subList(start, clock).any { it.reference() == field.toString() } } &&
            code.none { it.reference().startsWith(RUNTIME) }
        if (!expected) throw failure("weather request")

        val original = body.newLabelForIndex(start)
        val useBody = body.newLabelForIndex(clock)
        // v8 to v11 are first written later in this case.
        body.insert(start, listOf(
            BuilderInstruction22c(Opcode.IGET, 8, 7, stepField),
            BuilderInstruction21t(Opcode.IF_NEZ, 8, original),
            BuilderInstruction22c(Opcode.IGET_OBJECT, 8, 7, locationField),
            BuilderInstruction21c(Opcode.CHECK_CAST, 8, ImmutableTypeReference(LOCATION)),
            BuilderInstruction22c(Opcode.IGET, 9, 8, latitudeField),
            BuilderInstruction22c(Opcode.IGET, 10, 8, longitudeField),
            BuilderInstruction22c(Opcode.IGET_OBJECT, 11, 7, languageField),
            BuilderInstruction21c(Opcode.CHECK_CAST, 11, ImmutableTypeReference(STRING)),
            BuilderInstruction35c(Opcode.INVOKE_STATIC, 3, 9, 10, 11, 0, 0,
                ImmutableMethodReference("$RUNTIME/OpenMeteo;", "forecast", listOf("F", "F", STRING), STRING)),
            BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 1),
            BuilderInstruction21t(Opcode.IF_EQZ, 1, original),
            // Niagara's error code for a body it cannot parse.
            BuilderInstruction11n(Opcode.CONST_4, 2, 5),
            BuilderInstruction20t(Opcode.GOTO_16, useBody),
        ))
    }

    /** Lets the helper change the OpenWeather intent just before Niagara starts it. */
    fun preferBreezy(lookup: (String) -> MutableClass) {
        val body = body(lookup, longPressType, longPressMethod, listOf(OBJECT, OBJECT))
        val code = body.instructions.toList()
        val name = code.indexOfFirst { it.reference() == "uk.co.openweather.MainActivity" }
        // new Intent(MAIN).setClassName(...).addCategory(LAUNCHER) in v4, then the context into v0.
        val start = name + 8
        val expected = name > 0 && start < code.size &&
            code[name + 4].let { it.reference().startsWith("Landroid/content/Intent;->setClassName(") && it.registers() == listOf(4, 1, 3) } &&
            code[name + 7].isAt(Opcode.IGET_OBJECT, 0) && code[name + 7].reference().endsWith(":Landroid/content/Context;") &&
            code[start].let { it.opcode == Opcode.INVOKE_STATIC && it.registers() == listOf(4, 0, 2) } &&
            code.none { it.reference().startsWith(RUNTIME) }
        if (!expected) throw failure("weather long press")
        body.insert(start, listOf(
            BuilderInstruction35c(Opcode.INVOKE_STATIC, 2, 4, 0, 0, 0, 0, ImmutableMethodReference(
                "$RUNTIME/WeatherApp;", "preferBreezy",
                listOf("Landroid/content/Intent;", "Landroid/content/Context;"), "V",
            )),
        ))
    }

    private fun body(
        lookup: (String) -> MutableClass, type: String, name: String, parameters: List<String>,
    ): MutableMethodImplementation = lookup(type).takeIf { it.type == type }?.methods?.singleOrNull {
        it.name == name && it.parameterTypes.map(CharSequence::toString) == parameters && it.returnType == OBJECT
    }?.implementation as? MutableMethodImplementation ?: throw failure(type)

    private fun MutableMethodImplementation.insert(index: Int, added: List<BuilderInstruction>) =
        added.forEachIndexed { offset, instruction -> addInstruction(index + offset, instruction) }

    private fun Instruction.reference() = (this as? ReferenceInstruction)?.reference?.toString().orEmpty()

    private fun Instruction.isAt(opcode: Opcode, register: Int, reference: String = reference()) =
        this.opcode == opcode && (this as OneRegisterInstruction).registerA == register && reference() == reference

    private fun Instruction.registers() = (this as FiveRegisterInstruction).let {
        listOf(it.registerC, it.registerD, it.registerE, it.registerF, it.registerG).take(it.registerCount)
    }

    private fun failure(part: String) = PatchException("Unexpected Niagara $part; the input is not the analyzed original.")
}
