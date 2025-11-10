package com.octomobi.backendmarketing.service.crypt;

import lombok.NonNull;

import java.nio.ByteBuffer;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class SmsEncoderDecoder {

    private final static int  MAX_SMS_UD_LEN = 130;

    private final @NonNull OtaUtils ota;
    private final @NonNull SmsUtils sms;
    private final @NonNull ByteBuffer main;
    private final @NonNull ByteBuffer aux;
    public SmsEncoderDecoder(
            int bufferCapacity
    ) {
        ota = new OtaUtils();
        sms = new SmsUtils();
        main = ByteBuffer.allocate(bufferCapacity);
        aux = ByteBuffer.allocate(bufferCapacity);
    }



    public List<ByteBuffer> cmdToSms(ByteBuffer command, ScpAttributes scp, long cntr) {
        main.clear();
        aux.clear();
        ota.putSCP(main, command.asReadOnlyBuffer(), aux,scp, cntr);
        main.flip();
        if(main.limit() <= MAX_SMS_UD_LEN) {
            aux.clear();
            sms.putSCPOrdinaryHeader(aux);
            aux.put(main);
            aux.flip();
            return Stream.of(ByteBuffer.allocate(aux.limit()).put(aux.asReadOnlyBuffer()).flip()).toList();
        }
        int smsCount = ((main.limit() + MAX_SMS_UD_LEN - 1)/ MAX_SMS_UD_LEN);
        if(smsCount>=256) {
            throw new IllegalArgumentException("length can't be more than 255");
        }
        ArrayList<ByteBuffer> retval = new ArrayList<>(smsCount);
        for(int smsCntr = 0; smsCntr< smsCount; ++smsCntr) {
            aux.clear();
            sms.putSCPConcatenatedHeader(
                    aux,
                    (byte)(cntr & 0xFF), //the last byte of cntr
                    (byte)smsCount,
                    (byte)(smsCntr+1)
            );
            int remaining = main.remaining();
            if(remaining >= MAX_SMS_UD_LEN) {
                remaining = MAX_SMS_UD_LEN;
            }
            aux.put(main.slice(main.position(),remaining).asReadOnlyBuffer());
            main.position(main.position()+remaining);
            aux.flip();
            retval.add(ByteBuffer.allocate(aux.limit()).put(aux.asReadOnlyBuffer()).flip());
        }
        if(main.position()!=main.limit()) {
            throw new AssertionError("invalid reading");
        }
        return retval;
    }

    public Map.Entry<ByteBuffer, SrpAttributes> smsToRsp(ByteBuffer command, ScpAttributes scpParams) {
        main.clear();
        aux.clear();
        if(command.get()!=0x02) throw new IllegalArgumentException();
        if(command.get()!=0x71) throw new IllegalArgumentException();
        if(command.get()!=0x00) throw new IllegalArgumentException();
        SrpAttributes attr = ota.putDataFromSRP(main,command.asReadOnlyBuffer(),aux,scpParams);
        main.flip();
        return new AbstractMap.SimpleImmutableEntry<>(
                ByteBuffer.allocate(main.limit()).put(main.asReadOnlyBuffer()).flip(),
                attr
        );
    }
}
