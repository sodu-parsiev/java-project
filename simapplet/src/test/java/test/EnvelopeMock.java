package test;

public class EnvelopeMock {
    public static byte ITEM_IDENTIFIER = (byte)7;
    private static final short START_OFFSET = 19;

    private byte[] buffer;
    private byte size;

    public void clear() {
        buffer = null;
        size = 0;
    }

    public void setBuffer(byte[] buffer) {
        this.buffer = buffer;
        this.size = (byte)buffer.length;
    }
    public short getTPUDLOffset() {
        return START_OFFSET;
    }

    byte getItemIdentifier() {
        return ITEM_IDENTIFIER;
    }

    public byte getValueByte(short offset) {
        if(offset == START_OFFSET) return size;
        return buffer[offset-START_OFFSET-1];
    }


    public short copyValue(short valueOffset, byte[] dstBuffer, short dstOffset, short dstLength) {
        System.arraycopy(buffer, valueOffset-START_OFFSET-1,dstBuffer,dstOffset,dstLength);
        return dstLength;
    }

}
