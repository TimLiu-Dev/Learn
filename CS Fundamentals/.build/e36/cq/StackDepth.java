import java.lang.classfile.*;
import java.lang.constant.*;
import static java.lang.constant.ConstantDescs.CD_int;

public class StackDepth {
    public static void main(String[] args) throws Exception {
        byte[] bytes = ClassFile.of().build(ClassDesc.of("Calc"), cls ->
                cls.withMethodBody("f", MethodTypeDesc.of(CD_int), ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                        code -> code.bipush(7).iconst_2().isub().iconst_3().imul().ireturn()));
        var attr = ClassFile.of().parse(bytes).methods().get(0).findAttribute(Attributes.code()).get();
        Class<?> calc = new ClassLoader() {
            Class<?> load() { return defineClass("Calc", bytes, 0, bytes.length); }
        }.load();
        System.out.println(calc.getMethod("f").invoke(null) + " " + attr.maxStack());
    }
}
