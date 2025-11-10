package com.octomobi.backendmarketing.service.crypt;

import lombok.NonNull;

import java.nio.ByteBuffer;

public class SmsUtils {

    public static void formatError(String format, Object... args) {
        throw new IllegalArgumentException(String.format(format, args));
    }
    public void checkSmsSCPHeader(@NonNull ByteBuffer input) {

      byte udhl = input.get();
      if (udhl != 0x02) {
         formatError("invalid format of scp: udhl (%d) != 0x02", udhl);
      }
      byte ieia = input.get();
      if (ieia != 0x70) {
         formatError("invalid format of scp: ieia (%d) != 0x70", udhl);
      }

      byte ieilda = input.get();
      if (ieilda != 0x00) {
         formatError("invalid format of scp: ieilda (%d) != 0x00", ieilda);
      }
    }
    public void checkSmsSRPHeader(@NonNull ByteBuffer input) {

        byte udhl = input.get();
        if (udhl != 0x02) {
            formatError("invalid format of scp: udhl (%d) != 0x02", udhl);
        }
        byte ieia = input.get();
        if (ieia != 0x71) {
            formatError("invalid format of scp: ieia (%d) != 0x71", udhl);
        }

        byte ieilda = input.get();
        if (ieilda != 0x00) {
            formatError("invalid format of scp: ieilda (%d) != 0x00", ieilda);
        }
    }
    public void putSCPOrdinaryHeader(@NonNull ByteBuffer output) {
        output.put((byte)0x02); //udhl
        output.put((byte)0x70); //ieia
        output.put((byte)0x00); //ieilda
    }
    public void putSCPConcatenatedHeader(@NonNull ByteBuffer output, byte ref, byte len, byte num) {
        if(num == 1) {
            output.put((byte) 0x07); //udhl
        } else {
            output.put((byte) 0x05); //udhl
        }
        output.put((byte)0x00); // concatenated tag
        output.put((byte)0x03); // concatenated header length
        output.put(ref);
        output.put(len);
        output.put(num);
        if(num == 1) {
            output.put((byte) 0x70); // scp tag
            output.put((byte) 0x00); //scp header length
        }
    }
}
