import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.TypeKind;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PatchResources {
    private static final ClassDesc RESOURCE_LOADER =
            ClassDesc.of("javax.microedition.lcdui.ResourceLoader");
    private static final ClassDesc CANVAS =
            ClassDesc.of("javax.microedition.lcdui.Canvas");
    private static final ClassDesc INPUT_STREAM = ClassDesc.of("java.io.InputStream");
    private static final MethodTypeDesc ORIGINAL =
            MethodTypeDesc.of(INPUT_STREAM, ConstantDescs.CD_String);
    private static final MethodTypeDesc REPLACEMENT =
            MethodTypeDesc.of(INPUT_STREAM, ConstantDescs.CD_Class, ConstantDescs.CD_String);
    private static final MethodTypeDesc INT_TO_INT =
            MethodTypeDesc.of(ConstantDescs.CD_int, ConstantDescs.CD_int);

    public static void main(String[] args) throws Exception {
        int[] replacements = {0};
        Path classes = Path.of(args[0]);
        ClassFile classFile = ClassFile.of();
        ClassTransform redirectResourceLookup = ClassTransform.transformingMethodBodies((code, element) -> {
            if (element instanceof InvokeInstruction call
                    && call.opcode() == Opcode.INVOKEVIRTUAL
                    && call.owner().asSymbol().equals(ConstantDescs.CD_Class)
                    && call.name().equalsString("getResourceAsStream")
                    && call.typeSymbol().equals(ORIGINAL)) {
                code.invokestatic(RESOURCE_LOADER, "open", REPLACEMENT);
                replacements[0]++;
            } else {
                code.with(element);
            }
        });
        for (String name : new String[]{"a.class", "l.class"}) {
            Path file = classes.resolve(name);
            Files.write(file, classFile.transformClass(classFile.parse(file), redirectResourceLookup));
        }
        if (replacements[0] == 0) {
            throw new IllegalStateException("Expected resource lookups, found 0");
        }

        int[] hooks = {0, 0, 0};
        ClassTransform eCheats = (cb, ce) -> {
            if (ce instanceof MethodModel mm && mm.methodName().equalsString("a")) {
                String desc = mm.methodType().stringValue();
                if ("(Le;IZ)V".equals(desc)) {
                    cb.transformMethod(mm, (mb, me) -> {
                        if (me instanceof CodeModel cm) {
                            mb.transformCode(cm, (code, element) -> {
                                code.with(element);
                                if (element instanceof FieldInstruction fi
                                        && fi.opcode() == Opcode.GETSTATIC
                                        && fi.owner().name().equalsString("f")
                                        && fi.name().equalsString("e")) {
                                    code.getstatic(CANVAS, "cheatGodMode", ConstantDescs.CD_boolean);
                                    code.ior();
                                    hooks[0]++;
                                }
                            });
                        } else {
                            mb.with(me);
                        }
                    });
                    return;
                } else if ("(ILe;)Z".equals(desc)) {
                    cb.transformMethod(mm, (mb, me) -> {
                        if (me instanceof CodeModel cm) {
                            mb.transformCode(cm, (code, element) -> {
                                code.with(element);
                                if (element instanceof LoadInstruction li
                                        && li.typeKind() == TypeKind.INT
                                        && li.slot() == 0) {
                                    code.invokestatic(CANVAS, "filterEnemyDamage", INT_TO_INT);
                                    hooks[1]++;
                                }
                            });
                        } else {
                            mb.with(me);
                        }
                    });
                    return;
                } else if ("(Le;IIIZIIIZ)V".equals(desc)) {
                    cb.transformMethod(mm, (mb, me) -> {
                        if (me instanceof CodeModel cm) {
                            mb.transformCode(cm, (code, element) -> {
                                code.with(element);
                                if (element instanceof LoadInstruction li
                                        && li.typeKind() == TypeKind.INT
                                        && li.slot() == 11) {
                                    code.invokestatic(CANVAS, "filterAmmoCost", INT_TO_INT);
                                    hooks[2]++;
                                }
                            });
                        } else {
                            mb.with(me);
                        }
                    });
                    return;
                }
            }
            cb.with(ce);
        };

        // eCheats temporarily disabled due to d8 crash on e.class
    }
}
