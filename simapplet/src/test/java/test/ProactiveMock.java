package test;


import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import static sim.toolkit.ToolkitConstants.*;

public class ProactiveMock {

    private final ProactiveResponseMock proactiveResponseMock = new ProactiveResponseMock();

    public ProactiveResponseMock getResponseMock() {
        return proactiveResponseMock;
    }

    public static class TagByteItem {
        byte[] value;

    }

    public void clear() {
        type = 0;
        qualifier = 0;
        dstDevice = 0;
        tags = null;
    }

    private byte type;
    private byte qualifier;
    private byte dstDevice;

    private HashMap<Byte, TagByteItem> tags = null;

    public void init(byte type, byte qualifier, byte dstDevice) {
        this.type = type;
        this.qualifier = qualifier;
        this.dstDevice = dstDevice;
        tags = new HashMap<>();

    }

    public byte send()  {
        switch (this.type) {
            case PRO_CMD_SELECT_ITEM:

                proactiveResponseMock.itemIdentifier = 1; // get info
                return RES_CMD_PERF;

            case PRO_CMD_SEND_SHORT_MESSAGE:

                System.out.println("SEND_SHORT_MESSAGE");
                TagByteItem tgg = tags.get(TAG_SMS_TPDU);
                StringBuilder hexStringg = new StringBuilder();
                for (byte b : tgg.value) {
                    hexStringg.append(String.format("%02X", b));
                }
                System.out.println("hex = " + hexStringg);
                return RES_CMD_PERF;

            case PRO_CMD_DISPLAY_TEXT:
                System.out.println("DISPLAY_TEXT");
                TagByteItem tg = tags.get(TAG_TEXT_STRING);

                System.out.println("dcs = "+tg.value[0]);
                System.out.println("value utf-8 = "+ new String(tg.value,1, tg.value.length-1, StandardCharsets.UTF_8));
                StringBuilder hexString = new StringBuilder();
                for (byte b : tg.value) {
                    hexString.append(String.format("%02X", b));
                }
                System.out.println("hex = " + hexString);

                return RES_CMD_PERF;
            case PRO_CMD_SEND_USSD:
                System.out.println("SEND_USSD");
                TagByteItem tgc = tags.get(TAG_USSD_STRING);
                StringBuilder hexStringc = new StringBuilder();
                for (byte b : tgc.value) {
                    hexStringc.append(String.format("%02X", b));
                }
                System.out.println("hex = " + hexStringc);
                return RES_CMD_PERF;

            case PRO_CMD_SET_UP_CALL:
                System.out.println("SET_UP_CALL");
                TagByteItem tgs = tags.get(TAG_ADDRESS);
                StringBuilder hexStrings = new StringBuilder();
                for (byte b : tgs.value) {
                    hexStrings.append(String.format("%02X", b));
                }
                System.out.println("hex = " + hexStrings);
                return RES_CMD_PERF;
            case PRO_CMD_LAUNCH_BROWSER:
                System.out.println("LAUNCH_BROWSER");
                TagByteItem tgl = tags.get(TAG_URL);
                StringBuilder hexStringl = new StringBuilder();
                for (byte b : tgl.value) {
                    hexStringl.append(String.format("%02X", b));
                }
                System.out.println("hex = " + hexStringl);
                return RES_CMD_PERF;

        }
        throw new IllegalStateException("unknonwn type "+ this.type);


    }


    public void initDisplayText(
            byte qualifier,
            byte dcs,
            byte[] buffer,
            short offset,
            short length
    ) {
        this.type = PRO_CMD_DISPLAY_TEXT;
        this.qualifier = qualifier;
        this.tags = new HashMap<>();
        appendTLV(TAG_TEXT_STRING,dcs, buffer, offset, length);
    }

    public void appendTLV(byte tag, byte[] value, short valueOffset, short valueLength) {
        TagByteItem item = new TagByteItem();
        item.value = new byte[valueLength];
        System.arraycopy(value, valueOffset, item.value, 0, valueLength);
        tags.put(tag, item);
    }

    public void appendTLV(byte tag, byte value1, byte[] value2, short value2Offset, short value2Length)  {
        TagByteItem item = new TagByteItem();
        item.value = new byte[value2Length +1];
        item.value[0] = value1;
        System.arraycopy(value2, value2Offset, item.value, 1, value2Length);
        tags.put(tag, item);
    }

    public void appendTLV(byte tag, byte value)  {
        TagByteItem item = new TagByteItem();
        item.value = new byte[1];
        item.value[0] = value;
        tags.put(tag, item);
    }

    public void appendTLV(byte tag, byte value1, byte value2)  {
        TagByteItem item = new TagByteItem();
        item.value = new byte[2];
        item.value[0] = value1;
        item.value[1] = value2;
        tags.put(tag, item);
    }


}
