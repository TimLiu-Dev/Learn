import java.nio.file.Files;
import java.nio.file.Path;

public class AddModule {
    // A complete WebAssembly module, byte by byte: (func (export "add") (param i32 i32) (result i32)
    //   local.get 0  local.get 1  i32.add)
    static final int[] MODULE = {
        0x00, 0x61, 0x73, 0x6d,             // magic: "\0asm"
        0x01, 0x00, 0x00, 0x00,             // version 1
        0x01, 0x07, 0x01,                   // type section (id 1), 7 bytes, 1 type:
        0x60, 0x02, 0x7f, 0x7f, 0x01, 0x7f, //   func (i32, i32) -> i32
        0x03, 0x02, 0x01, 0x00,             // function section (id 3): 1 function, of type 0
        0x07, 0x07, 0x01,                   // export section (id 7), 1 export:
        0x03, 0x61, 0x64, 0x64, 0x00, 0x00, //   "add" -> function 0
        0x0a, 0x09, 0x01,                   // code section (id 10), 1 body:
        0x07, 0x00,                         //   7 bytes, no extra locals
        0x20, 0x00,                         //   local.get 0   push a
        0x20, 0x01,                         //   local.get 1   push b
        0x6a,                               //   i32.add       pop 2, push a + b
        0x0b,                               //   end           the stack's top is the result
    };

    public static void main(String[] args) throws Exception {
        byte[] bytes = new byte[MODULE.length];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) MODULE[i];   // Java bytes are signed
        Files.write(Path.of("add.wasm"), bytes);
        System.out.println("wrote add.wasm, " + bytes.length + " bytes");
    }
}
