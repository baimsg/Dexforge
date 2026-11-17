package com.baimsg.framework.apk

/**
 * Create by Baimsg on 2025/2/25
 *
 */
// Keep this in sync with https://cs.android.com/android/platform/superproject/+/master:libcore/libart/src/main/java/dalvik/system/VMRuntime.java
public object VMRuntime {
    public const val ABI_ARMEABI: String = "armeabi"
    public const val ABI_ARMEABI_V7A: String = "armeabi-v7a"
    public const val ABI_MIPS: String = "mips"
    public const val ABI_MIPS64: String = "mips64"
    public const val ABI_X86: String = "x86"
    public const val ABI_X86_64: String = "x86_64"
    public const val ABI_ARM64_V8A: String = "arm64-v8a"
    public const val ABI_ARM64_V8A_HWASAN: String = "arm64-v8a-hwasan"

    public const val INSTRUCTION_SET_ARM: String = "arm"
    public const val INSTRUCTION_SET_MIPS: String = "mips"
    public const val INSTRUCTION_SET_MIPS64: String = "mips64"
    public const val INSTRUCTION_SET_X86: String = "x86"
    public const val INSTRUCTION_SET_X86_64: String = "x86_64"
    public const val INSTRUCTION_SET_ARM64: String = "arm64"

    private val ABI_TO_INSTRUCTION_SET_MAP: MutableMap<String, String> = HashMap(16)

    init {
        ABI_TO_INSTRUCTION_SET_MAP[ABI_ARMEABI] = INSTRUCTION_SET_ARM
        ABI_TO_INSTRUCTION_SET_MAP[ABI_ARMEABI_V7A] = INSTRUCTION_SET_ARM
        ABI_TO_INSTRUCTION_SET_MAP[ABI_MIPS] = INSTRUCTION_SET_MIPS
        ABI_TO_INSTRUCTION_SET_MAP[ABI_MIPS64] = INSTRUCTION_SET_MIPS64
        ABI_TO_INSTRUCTION_SET_MAP[ABI_X86] = INSTRUCTION_SET_X86
        ABI_TO_INSTRUCTION_SET_MAP[ABI_X86_64] = INSTRUCTION_SET_X86_64
        ABI_TO_INSTRUCTION_SET_MAP[ABI_ARM64_V8A] = INSTRUCTION_SET_ARM64
        ABI_TO_INSTRUCTION_SET_MAP[ABI_ARM64_V8A_HWASAN] = INSTRUCTION_SET_ARM64
    }

    /**
     * 获取指令集
     */
    @JvmStatic
    public fun getInstructionSet(abi: String): String {
        val instructionSet = ABI_TO_INSTRUCTION_SET_MAP[abi]
        requireNotNull(instructionSet) { "Unsupported ABI: $abi" }
        return instructionSet
    }

    /**
     * 是否是64位指令集
     * @param instructionSet 指令集
     */
    @JvmStatic
    public fun is64BitInstructionSet(instructionSet: String): Boolean {
        return INSTRUCTION_SET_ARM64 == instructionSet ||
                INSTRUCTION_SET_X86_64 == instructionSet ||
                INSTRUCTION_SET_MIPS64 == instructionSet
    }

    /**
     * 是64位
     */
    @JvmStatic
    public fun is64BitAbi(abi: String): Boolean {
        return is64BitInstructionSet(getInstructionSet(abi))
    }
}
