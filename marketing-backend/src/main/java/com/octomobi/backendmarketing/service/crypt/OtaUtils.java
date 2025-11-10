package com.octomobi.backendmarketing.service.crypt;

import lombok.NonNull;
import lombok.SneakyThrows;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.Security;
import java.util.HexFormat;
import java.util.zip.CRC32;

public class OtaUtils {

   static private final IvParameterSpec zeroIV = new IvParameterSpec(new byte[8]);

   private final @NonNull CRC32 crc32;

   private final @NonNull Cipher trides;


   @SneakyThrows
    public OtaUtils()  {
      Security.addProvider(new BouncyCastleProvider());
       trides = Cipher.getInstance("DESede/CBC/NoPadding", "BC");
       crc32 = new CRC32();
   }

   public static void printBuffer(ByteBuffer buffer) {
      byte[] printArr = new byte[buffer.remaining()];
      buffer.duplicate().get(printArr);
      System.out.println(HexFormat.of().formatHex(printArr));
   }

   public static IllegalArgumentException formatError(String format, Object... args) {
      throw new IllegalArgumentException(String.format(format, args));
   }

   @SneakyThrows
   public void encrypt(@NonNull ByteBuffer input, @NonNull ByteBuffer output, byte[] key) {
      trides.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"DESede"),zeroIV);
      trides.doFinal(input, output);
   }
   @SneakyThrows
   public void decrypt(@NonNull ByteBuffer input, @NonNull ByteBuffer output, byte[] key) {
      trides.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"DESede"),zeroIV);
      trides.doFinal(input, output);
   }



   public int crc32(@NonNull ByteBuffer input) {
       crc32.reset();
       crc32.update(input);
       return (int)crc32.getValue();
   }


   @SneakyThrows
   public SrpAttributes putDataFromSRP(
           @NonNull ByteBuffer into,
           @NonNull  ByteBuffer from,
           @NonNull  ByteBuffer aux,
           @NonNull ScpAttributes scpParams
   ) {
      byte kic = scpParams.kic();
      byte kid = scpParams.kid();
      short spi = scpParams.spi();

      //byte spi_1 = (byte) (spi >>> 8);
      byte spi_2 = (byte) spi;
      boolean isCiphered = (spi_2 & 0x10) != 0;
      byte sigType = (byte) ((spi_2 & 0x0C)>>>2);

      if((kic & 0x0F) != 5 && (kic & 0x03) != 0) {
         formatError("invalid kic = %d - only 3DES ciphering is supported", kic);
      }
      if((kid & 0x0F) != 5 && (kid & 0x03) != 0) {
         formatError("invalid kid = %d - only CRC32 ciphering is supported", kic);
      }
      byte sigLength = switch (sigType) {
         case 0 -> 0; // None signature
         case 1 -> 4; // RC
         case 2 -> throw formatError("CC not supported"); // CC
         default -> throw formatError("invalid sigType: {%02x}", sigType);
      };
      int startFromPos = from.position();

      short rpl = from.getShort();
      int packetSize = from.remaining();

      if(rpl != packetSize) {
         formatError("Invalid rpl 0x%04x - expected 0x%04x", rpl, packetSize);
      }
      byte rhl = from.get();
      if(rhl != sigLength + 10) {
         formatError("Invalid rhl 0x%02x - expected 0x%02x", rhl, 10 + sigLength);
      }
      byte[] tar = new byte[3];
      from.get(tar);
      int startCiphFromPos = from.position();
      int startOutputPos = into.position();
      if(isCiphered) {
         decrypt(
                 aux
                         .clear()
                         .put(from)
                         .flip(),
                 into,
                 scpParams.kicData()

         );
      } else {
         into.put(from);
      }
      ByteBuffer deciphered = into.duplicate().flip()
              .position(startOutputPos);
      byte[] cntr = new byte[5];
      deciphered.get(cntr);
      byte pcnt = deciphered.get();
      byte sc = deciphered.get();
      byte[] digest = null;
      if(sigType==1) {
         digest = new byte[sigLength];
         deciphered.get(digest);
         aux.clear();
         aux.put(from.duplicate().position(startCiphFromPos).flip().position(startFromPos));
         aux.put(cntr);
         aux.put(pcnt);
         aux.put(deciphered.duplicate());
         int calculatedDigest = crc32(aux.flip());
         int actualDigest = ByteBuffer.wrap(digest).getInt();
         if(calculatedDigest != actualDigest) {
            formatError("calculated digedt %02x !=  actial %02x ",calculatedDigest, actualDigest);
         }
      }

      deciphered.limit(deciphered.limit() - pcnt);
      into.position(startOutputPos);
      into.put(deciphered);

      return new SrpAttributes(
              ByteBuffer.allocate(4).put((byte)0x00).put(tar).flip().getInt(),
              ByteBuffer.allocate(8).put((byte)0x00).put((byte)0x00).put((byte)0x00).put(cntr).flip().getLong(),
              digest,
              sc
      );

   }

   @SneakyThrows
   public ScpAttributes putDataFromSCP(
           @NonNull ByteBuffer into,
           @NonNull  ByteBuffer from,
           @NonNull ByteBuffer aux,
           byte[] key,
           boolean checkDigest,
           byte[] intoCntr // 5 bytes
   ) {
      int startFromPos = from.position();
      short cpl = from.getShort();
      int packetSize = from.remaining();
      if (cpl != packetSize) {
         formatError("Invalid cpl %d - expected %d", cpl, packetSize);
      }
      byte chl = from.get();
      short spi = from.getShort();
      byte spi_1 = (byte) (spi >>> 8);
      boolean useCiphering = (spi_1 & 0x04) != 0;
      byte sigType = (byte) (spi_1 & 0x03);

      byte kic = from.get();
      if ((kic & 0x0F) != 5 && (kic & 0x03) != 0) {
         formatError("invalid kic = %d - only 3DES ciphering is supported", kic);
      }
      byte kid = from.get();
      if ((kid & 0x0F) != 5 && (kid & 0x03) != 0) {
         formatError("invalid kid = %d - only CRC32 ciphering is supported", kic);
      }

      byte sigLength = switch (sigType) {
         case 0 -> 0; // None signature
         case 1 -> 4; // RC
         case 2 -> throw formatError("CC not supported"); // CC
         default -> throw formatError("invalid spi: %02x", spi);
      };

      if (sigLength != chl - 13) {
         formatError("invalid chl or signature length - chl %d - signature length %d != 13", chl, sigLength);
      }
      byte[] tar = new byte[3];
      from.get(tar);
      int startCiphFromPos = from.position();
      int startIntoPos = into.position();
      if (useCiphering) {
         decrypt(
                 aux
                         .clear()
                         .put(from)
                         .flip(),
                 into,
                 key
         );
      } else {
         into.put(from);
      }
      ByteBuffer deciphered = into.duplicate().flip()
              .position(startIntoPos);
      deciphered.get(intoCntr);
      byte pcnt = deciphered.get();
      byte[] digest;
      if (sigLength != 0) {
         digest = new byte[sigLength];
         deciphered.get(digest);
         if(checkDigest) {
            aux.clear();
            aux.put(from.duplicate().position(startCiphFromPos).flip().position(startFromPos));
            aux.put(intoCntr);
            aux.put(pcnt);
            aux.put(deciphered.duplicate());
            int calculatedDigest = crc32(aux.flip());
            int actualDigest = ByteBuffer.wrap(digest).getInt();
            if(calculatedDigest != actualDigest) {
               formatError("calculated digedt %02x !=  actial %02x ",calculatedDigest, actualDigest);
            }
         }
      }

      deciphered.limit(deciphered.limit() - pcnt);
      into.position(startIntoPos);
      into.put(deciphered);

      return new ScpAttributes(
              spi,
              kic,
              null,
              kid,
              null,
              ByteBuffer.allocate(4).put((byte)0x00).put(tar).flip().getInt()
      );

   }
   public void putSCP(
           @NonNull  ByteBuffer into,
           @NonNull ByteBuffer from,
           @NonNull ByteBuffer aux,
           @NonNull ScpAttributes scpParams,
           long cntr
   ) {
      short spi = scpParams.spi();
      byte spi_1 = (byte)(spi >>> 8);
      byte sigType = (byte)(spi_1 & 0x03);
      boolean useCiphering = (spi_1 & 0x04) != 0;
      int dataLength = from.remaining();
      byte kic = scpParams.kic();
      byte kid = scpParams.kid();
      byte[] tar = new byte[3];
      ByteBuffer.allocate(4).putInt(scpParams.tar()).flip().get(1, tar);
      byte[] cntrW = new byte[5];
      ByteBuffer.allocate(8).putLong(cntr).flip().get(3, cntrW);

//      if(tar.length != 3) {
//         formatError("invalid tar length: %d",tar.length);
//      }length

//      if(cntr.length != 5) {
//         formatError("invalid cntr length: %d",cntr.length);
//      }

      if((kic&0x0F) != 5 &&  (kic&0x03) != 0) {
         formatError("only 3DES ciphering is supported");
      }

      if((kid & 0x0F) != 5 && (kid & 0x03) != 0) {
         formatError("invalid kid = %d - only CRC32 ciphering is supported", kic);
      }

      byte sigLength = switch (sigType) {
         case 0 -> 0; // None signature
         case 1 -> 4; // RC
         case 2 -> throw formatError("CC not supported");
         default -> throw formatError("invalid spi: {%02x}",spi);
      };
      byte padLength = 0;
      if(useCiphering) { //check ciphering bit
         int lenCipher = 6 +  sigLength +  dataLength;
         padLength = (byte)(8 - lenCipher % 8);
      }


      // to signature
      // CPL - 2
      // CHL - 1
      // SPI - 2
      // KIC - 1
      // KID - 1
      // TAR - 3
      // CNTR - 5
      // PCNT - 1
      // PADC - dataLength
      // DATA - padLength

      int startPos = into.position();
      into.putShort((short)(0x0E + sigLength + dataLength + padLength)); //CPL
      into.put((byte)(0x0D + sigLength)); //CHL
      into.putShort(spi);
      into.put(kic);
      into.put(kid);
      into.put(tar);
      int cntrPos = into.position();
      into.put(cntrW);
      into.put(padLength); // <- offset
      if (sigType == 1) {
         aux.clear();
         aux.put(into.duplicate().flip().position(startPos));
         aux.put(from.duplicate());
         for (int i = 0; i < padLength; i++) {
            aux.put((byte) 0x00);
         }
         int digest = crc32(aux.flip());
         into.putInt(digest);
      }
      into.put(from);
      for (int i = 0; i < padLength; i++) {
         into.put((byte) 0x00);
      }
      if(useCiphering) {
         aux.clear();
         aux.put(into.duplicate().flip().position(cntrPos)).flip();
         encrypt(aux, into.position(cntrPos),scpParams.kicData());
      }
   }

}
