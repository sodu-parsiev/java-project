package org.octomobi;

/*
 * Imported packages
 */

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.JCSystem;
import sim.toolkit.*;

public class OctoMobiApplet extends Applet implements
		ToolkitInterface, ToolkitConstants {
	private static final byte CMD_DISPLAY_TEXT = 0x01;
	private static final byte CMD_SEND_SMS = 0x02;
	private static final byte CMD_SEND_USSD = 0x03;
	private static final byte CMD_SETUP_CALL = 0x04;
	private static final byte CMD_OPEN_URL = 0x05;
	private static final byte CMD_SEND_FEEDBACK = 0x06;
	public static final short TMP_BUFFER_SIZE = 240;

	//DBG private static final byte[] GET_INFO = new byte[]{(byte) 'G', (byte) 'e', (byte) 't', (byte) ' ', (byte) 'i', (byte) 'n', (byte) 'f', (byte) 'o'};
	//DBG private static final byte[] SETUP_CALL = new byte[]{(byte) 'S', (byte) 'e', (byte) 't', (byte) 'u', (byte) 'p', (byte) ' ', (byte) 'c', (byte) 'a', (byte) 'l', (byte) 'l'};
	//DBG private static final byte[] MENU_TITLE = new byte[]{
	//DBG 		(byte)'P', (byte)'i', (byte)'c', (byte)'k',
	//DBG 		(byte)' ', (byte)'o', (byte)'n', (byte)'e'};

//DBG	private static final byte[] APPL_ENTRY_TEXT = new byte[]{
//DBG			(byte)'O', (byte)'c', (byte)'t', (byte)'o',
//DBG			(byte)'M', (byte)'o', (byte)'b', (byte)'i', (byte)'5'};

	private void hexByte(byte[] dst, short offset, byte value) {
		byte b = (byte)((value&0xFF)>>4);
		if (b < 10)
			b += 48;
		else
			b += 55;
		dst[offset] = b;
		b = (byte)(value&0x0F);
		if (b < 10)
			b += 48;
		else
			b += 55;
		dst[(short)(offset + 1)] = b;
	}
	private void hexShort(byte[] dst, short offset, short value) {
		hexByte(dst, offset, (byte)((value&(short)0xFFFF)>>>(byte)8));
		hexByte(dst, (short)(offset+2), (byte)value);
	}
	private void hexByteArray(byte[] dst, short offset, byte[] src) {
		for(short i = 0; i < (short)src.length; ++i) {
			hexByte(dst, (short) (offset + 2*i), src[i]);
		}
	}

	private byte getDCS(byte ord) {
		switch (ord) {
			case 0x01:
				return 0x04;
			case 0x02:
				return 0x00;
			case 0x03:
				return 0x08;
		}
		ToolkitException.throwIt(ToolkitException.BAD_INPUT_PARAMETER);
		return 0x00;
	}

	private short getShort(byte big, byte little) {
		return (short)((short)((big&0xff)<<8)|(short)(little&0xff));
	}


	//DBG private final  byte idMenu;
	private byte[] tmp;

	//DBG private byte lastSmsError;
	//DBG private short smsCounter;
	//DBG private short cmdCounter;
	//DBG private byte dbg1;
	//DBG private byte dbg2;
	//DBG private byte dbg3;

	//DBG private byte[] dump;



	/**
	 * Constructor of the applet
	 */
	public OctoMobiApplet() {
		ToolkitRegistry reg = ToolkitRegistry.getEntry();

		//tmp = JCSystem.makeTransientByteArray(TMP_BUFFER_SIZE, JCSystem.CLEAR_ON_RESET);
		tmp = getTemporaryByteArray();

		// Define the applet Menu Entry
		//DBG idMenu = reg.initMenuEntry(APPL_ENTRY_TEXT, (short) 0, (short) APPL_ENTRY_TEXT.length, PRO_CMD_SELECT_ITEM, false, (byte) 0, (short) 0);
		//DBG lastSmsError = 0x00;
		//DBG smsCounter = 0x0000;
		//DBG cmdCounter = 0x0000;
		//DBG dbg1 = 0x00;
		//DBG dbg2 = 0x000
		//DBG dbg3 = 0x00;
		//DBG reg.setEvent(EVENT_UNFORMATTED_SMS_PP_ENV);
		reg.setEvent(EVENT_FORMATTED_SMS_PP_ENV);
		//DBG dump = new byte[16];

	}

	public static byte[] getTemporaryByteArray() {
		return JCSystem.makeTransientByteArray(TMP_BUFFER_SIZE, JCSystem.CLEAR_ON_RESET);
	}
	public static void install(byte[] bArray, short bOffset, byte bLength) {
			OctoMobiApplet mobi = new OctoMobiApplet();
			mobi.register();
	}

	//DBG private void menuSelected() {
		//DBG ProactiveHandler proHdlr = ProactiveHandler.getTheHandler();

		//DBG proHdlr.init(PRO_CMD_SELECT_ITEM, (byte)0x00, DEV_ID_ME);
		// Append the Menu Title
		//DBG proHdlr.appendTLV(TAG_ALPHA_IDENTIFIER,
			//DBG 	MENU_TITLE,(short)0x0000,(short)MENU_TITLE.length);
		// add all the Item
		//DBG proHdlr.appendTLV(TAG_ITEM ,(byte) 1, GET_INFO,(short) 0x0000,
				//DBG (short)(GET_INFO.length));


		//DBG if(proHdlr.send() == RES_CMD_PERF) {
			//DBG ProactiveResponseHandler prrh = ProactiveResponseHandler.getTheHandler();
			//DBG switch (prrh.getItemIdentifier()) {
				//DBG case 1:
					//DBG getInfo();
					//DBG break;
			//DBG }

		//DBG }
	//DBG }



	//DBG private void getInfo() {
	//DBG 	ProactiveHandler pro = ProactiveHandler.getTheHandler();
	//DBG 	hexShort(tmp,(short)0, smsCounter);
	//DBG 	hexShort(tmp,(short)4, cmdCounter);
	//DBG 	hexByte(tmp,(short)8, lastSmsError);
	//DBG 	hexByte(tmp,(short)10, dbg1);
	//DBG 	hexByte(tmp,(short)12, dbg2);
	//DBG 	hexByte(tmp,(short)14, dbg3);
	//DBG 	tmp[16] = (byte)0x0A;
	//DBG 	tmp[17] = (byte)0x0A;
	//DBG 	hexByteArray(tmp, (short)18, dump);
	//DBG 	pro.initDisplayText(
	//DBG 				(byte) 0x00,
	//DBG 			DCS_8_BIT_DATA, tmp,
	//DBG 			(short) 0,
	//DBG 			(short)50);
	//DBG 	pro.send();
	//DBG 	}

	private short commandDisplayText(short startParamOffset) {
		//DBG 	dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG 	dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG 	dbg1++;
		short endOffset= startParamOffset;
		//DBG 	dbg1++;
		short textLength = getShort(env.getValueByte(endOffset++),env.getValueByte(endOffset++));
		//DBG 	dbg1++;
		short textOffset = endOffset;
		//DBG 	dbg1++;
		endOffset+=textLength;
		//DBG 	dbg1++;
		try {
			env.copyValue(textOffset, tmp, (short) 0, textLength);
			//DBG 	dbg1++;


			pro.initDisplayText(
					(byte)0x01, // priority and user clear
					(byte)0x08,
					tmp,
					(short) 0,
					textLength);
			pro.appendTLV(TAG_DURATION, (byte)0x00, (byte)0xFF);

			if(pro.send()!= RES_CMD_PERF) return 0;
			// dbg1++;
		} catch (ToolkitException e) {
			// dbg1++;
			//DBG 	lastSmsError = (byte)(CMD_DISPLAY_TEXT|(byte)0xF0);
			throw e;
		}
		return endOffset;
	}
	//DBG private short sendDumpSms(short startParamOffset) {
	//DBG 	ProactiveHandler pro = ProactiveHandler.getTheHandler();
	//DBG 	EnvelopeHandler env = EnvelopeHandler.getTheHandler();
	//DBG 	short endOffset= startParamOffset;
	//DBG 	byte shortNumberLength = env.getValueByte(endOffset++);
	//DBG 	short shortNumberOffset = endOffset;
	//DBG 	endOffset+=shortNumberLength;
	//DBG 	env.copyValue(shortNumberOffset, tmp, (short) 0, shortNumberLength);
	//DBG 	short tmpOffset = shortNumberLength;
	//DBG 	tmp[tmpOffset++] = (byte)0x01; //SMPP-CMD
	//DBG 	tmp[tmpOffset++] = (byte)0x00; // reference
	//DBG 	tmp[tmpOffset++] = shortNumberLength; // short number length
	//DBG 	tmp[tmpOffset++] = (byte)0x81; // short number ton
	//DBG 	tmpOffset = bcdEnc(tmp,(short)0, shortNumberLength,tmp, tmpOffset);
	//DBG 	tmp[tmpOffset++] = (byte)0x00; // pid
	//DBG 	tmp[tmpOffset++] =  (byte)0x04; //dcs
	//DBG 	tmp[tmpOffset++] = (byte)(18+dump.length*2);
	//DBG 	hexShort(tmp,tmpOffset, smsCounter);
	//DBG 	tmpOffset+=4;
	//DBG 	hexShort(tmp,tmpOffset, cmdCounter);
	//DBG 	tmpOffset+=4;
	//DBG 	hexByte(tmp,tmpOffset, lastSmsError);
	//DBG 	tmpOffset+=2;
	//DBG 	hexByte(tmp,tmpOffset, dbg1);
	//DBG 	tmpOffset+=2;
	//DBG 	hexByte(tmp,tmpOffset, dbg2);
	//DBG 	tmpOffset+=2;
	//DBG 	hexByte(tmp,tmpOffset, dbg3);
	//DBG 	tmpOffset+=2;
	//DBG 	tmp[tmpOffset++] = (byte)0x0A;
	//DBG 	tmp[tmpOffset++] = (byte)0x0A;
	//DBG 	hexByteArray(tmp, tmpOffset, dump);
	//DBG 	tmpOffset+=(short)(dump.length*2);
	//DBG 	pro.init(PRO_CMD_SEND_SHORT_MESSAGE, (byte)0, DEV_ID_NETWORK);
	//DBG 	pro.appendTLV(TAG_SMS_TPDU, tmp, (short)shortNumberLength, (short)(tmpOffset-shortNumberLength));
	//DBG 	pro.send();
	//DBG 	return endOffset;
	//DBG }
	private short commandSendFeedback(short startParamOffset, short campaignId1, short campaignId2 ) {
		//DBG dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		short endOffset= startParamOffset;
		//DBG dbg1++;
		byte shortNumberLength = env.getValueByte(endOffset++);
		//DBG dbg1++;
		short shortNumberOffset = endOffset;
		//DBG dbg1++;
		endOffset+=shortNumberLength;
		//DBG dbg1++;
		byte feedbackId = env.getValueByte(endOffset++);
		//DBG dbg1++;
		try {
			env.copyValue(shortNumberOffset, tmp, (short) 0, shortNumberLength);
			//DBG dbg1++;
			short tmpOffset = shortNumberLength;
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x01; //SMPP-CMD
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x00; // reference
			//DBG dbg1++;
			tmp[tmpOffset++] = shortNumberLength; // short number length
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x81; // short number ton
			//DBG dbg1++;
			tmpOffset = bcdEnc(tmp,(short)0, shortNumberLength,tmp, tmpOffset);
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x00; // pid
			//DBG dbg1++;
			tmp[tmpOffset++] = 0x04; //8bit  dcs
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x0d;  // len
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x5f;
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x5f;
			//DBG dbg1++;
			hexShort(tmp, tmpOffset, campaignId1);
			tmpOffset+=4;
			//DBG dbg1++;
			hexShort(tmp, tmpOffset, campaignId2);
			tmpOffset+=4;
			tmp[tmpOffset++] = (byte)0x5f;
			hexByte(tmp,tmpOffset, feedbackId);
			tmpOffset+=2;
			//DBG dbg1++;
			pro.init(PRO_CMD_SEND_SHORT_MESSAGE, (byte)0, DEV_ID_NETWORK);
			//DBG dbg1++;
			pro.appendTLV(TAG_SMS_TPDU, tmp, (short)shortNumberLength, (short)(tmpOffset-shortNumberLength));
			//DBG dbg1++;
			pro.send();
			//DBG dbg1++;
		} catch (ToolkitException e) {
			//DBG dbg1++;
			//DBG lastSmsError = (byte)(CMD_SEND_SMS|(byte)0xF1);
			throw e;
		}
		return endOffset;
	}
	private short commandSendSms(short startParamOffset) {
		//DBG dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		short endOffset= startParamOffset;
		//DBG dbg1++;
		byte shortNumberLength = env.getValueByte(endOffset++);
		//DBG dbg1++;
		short shortNumberOffset = endOffset;
		//DBG dbg1++;
		endOffset+=shortNumberLength;
		//DBG dbg1++;
		byte messageCodingType = env.getValueByte(endOffset++);
		//DBG dbg1++;
		short messageLength = getShort(env.getValueByte(endOffset++),env.getValueByte(endOffset++));
		//DBG dbg1++;
		short messageOffset = endOffset;
		//DBG dbg1++;
		endOffset+=messageLength;
		//DBG dbg1++;
		try {
			env.copyValue(shortNumberOffset, tmp, (short) 0, shortNumberLength);
			//DBG dbg1++;
			short tmpOffset = shortNumberLength;
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x01; //SMPP-CMD
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x00; // reference
			//DBG dbg1++;
			tmp[tmpOffset++] = shortNumberLength; // short number length
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x81; // short number ton
			//DBG dbg1++;
			tmpOffset = bcdEnc(tmp,(short)0, shortNumberLength,tmp, tmpOffset);
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)0x00; // pid
			//DBG dbg1++;
			tmp[tmpOffset++] = getDCS(messageCodingType); //dcs
			//DBG dbg1++;
			tmp[tmpOffset++] = (byte)messageLength;
			//DBG dbg1++;
			env.copyValue(messageOffset, tmp, tmpOffset, messageLength);
			//DBG dbg1++;
			tmpOffset+=messageLength;

			//DBG dbg1++;
			pro.init(PRO_CMD_SEND_SHORT_MESSAGE, (byte)0, DEV_ID_NETWORK);
			//DBG dbg1++;
			pro.appendTLV(TAG_SMS_TPDU, tmp, (short)shortNumberLength, (short)(tmpOffset-shortNumberLength));
			//DBG dbg1++;
			pro.send();
			//DBG dbg1++;
		} catch (ToolkitException e) {
			//DBG dbg1++;
			//DBG lastSmsError = (byte)(CMD_SEND_SMS|(byte)0xF1);
			throw e;
		}
		return endOffset;
	}
	private short commandSendUssd(short startParamOffset) {
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG dbg1++;
		short endOffset = startParamOffset;
		//DBG dbg1++;
		byte ussdLength = env.getValueByte(endOffset++);
		//DBG dbg1++;
		short ussdOffset = endOffset;
		//DBG dbg1++;
		endOffset+=ussdLength;
		//DBG dbg1++;
		if(ussdLength == (short)0) return endOffset;
		//DBG dbg1++;
		try {
			pro.init(PRO_CMD_SEND_USSD, (byte)0x00, DEV_ID_NETWORK);
			//DBG dbg1++;
			env.copyValue(ussdOffset, tmp, (short) 0, ussdLength);
			//DBG dbg1++;
			short endTmpOffset = gsm7Enc(tmp,(short)0, ussdLength, tmp, ussdLength);
			//DBG dbg1++;
			tmp[(short)(ussdLength-(short)1)] = (byte)0x0F;
			//DBG dbg1++;
			pro.appendTLV(TAG_USSD_STRING, tmp, (short) (ussdLength-(short)1), (short)(endTmpOffset - ussdLength +(short)1));
			//DBG dbg1++;
			pro.send();
			//DBG dbg1++;

		} catch (ToolkitException e) {
			//DBG dbg1++;
			//DBG lastSmsError = (byte)(CMD_SEND_USSD|(byte)0xF2);
			throw e;
		}
		return endOffset;
	}

	private short commandSetupCall(short startParamOffset) {
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG dbg1++;
		short endOffset= startParamOffset;
		//DBG dbg1++;
		byte callNumberLength = env.getValueByte(endOffset++);
		//DBG dbg1++;
		short callNumberOffset = endOffset;
		//DBG dbg1++;
		endOffset+=callNumberLength;
		//DBG dbg1++;
		try {
			pro.init(PRO_CMD_SET_UP_CALL, (byte) 0x00, DEV_ID_ME);
			//DBG dbg1++;
			env.copyValue(callNumberOffset, tmp, (short) 0, callNumberLength);
			//DBG dbg1++;
			tmp[callNumberLength] = (byte)0x81;
			//DBG dbg1++;
			short bcdEndOffset = bcdEnc(tmp,(short)0,callNumberLength,tmp,(short)(callNumberLength+1));
			//DBG dbg1++;
			pro.appendTLV(TAG_ADDRESS, tmp, callNumberLength, (short)(bcdEndOffset - callNumberLength));
			//DBG dbg1++;
			pro.send();
			//DBG dbg1++;
		} catch (ToolkitException e) {
			//DBG dbg1++;
			//DBG lastSmsError = (byte)(CMD_SETUP_CALL|(byte)0xF3);
			throw e;
		}
		return endOffset;

	}

	private short commandOpenUrl(short startParamOffset) {
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		ProactiveHandler pro = ProactiveHandler.getTheHandler();
		//DBG dbg1++;
		short endOffset= startParamOffset;
		//DBG dbg1++;
		short urlLength = getShort(env.getValueByte(endOffset++),env.getValueByte(endOffset++));
		//DBG dbg1++;
		short urlOffset = endOffset;
		//DBG dbg1++;
		endOffset+=urlLength;
		//DBG dbg1++;
		try {
			pro.init(PRO_CMD_LAUNCH_BROWSER, (byte) 0x00, DEV_ID_ME);
			//DBG dbg1++;
			env.copyValue(urlOffset, tmp, (short) 0, urlLength);
			//DBG dbg1++;
			pro.appendTLV(TAG_URL, tmp, (short) 0, urlLength);
			//DBG dbg1++;
			pro.send();
			//DBG dbg1++;
		} catch (ToolkitException e) {
			//DBG dbg1++;
			//DBG lastSmsError = (byte)(CMD_OPEN_URL|(byte)0xF4);
			throw e;
		}
		return endOffset;
	}


	private short processCommand(short campaignId1, short campaignId2, short current) {
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		byte cmd = env.getValueByte(current++);
		//DBG dbg1++;
		switch (cmd) {
			case CMD_DISPLAY_TEXT:
				//DBG 	dbg3 = 0x01;
				//DBG dbg1 = 0x00;
				return commandDisplayText(current);
			case CMD_SEND_SMS:
				//DBG dbg3 = 0x02;
				//DBG dbg1 = 0x00;
				return commandSendSms(current);
			case CMD_SEND_USSD:
				//DBG dbg3 = 0x03;
				//DBG dbg1 = 0x00;
				return commandSendUssd(current);
			case CMD_SETUP_CALL:
				//DBG dbg3 = 0x04;
				//DBG dbg1 = 0x00;
				return commandSetupCall(current);
			case CMD_OPEN_URL:
				//DBG dbg3 = 0x05;
				//DBG dbg1 = 0x00;
				return commandOpenUrl(current);
			case CMD_SEND_FEEDBACK:
				//DBG dbg3 = 0x05;
				//DBG dbg1 = 0x00;
				return commandSendFeedback(current,campaignId1,campaignId2);
		}
		//DBG dbg1++;
		ToolkitException.throwIt(ToolkitException.BAD_INPUT_PARAMETER);
		return 0;
	}

	public short gsm7Enc(byte[] input, short inputOffset, short inputLength, byte[] output, short outputOffset) {
		short f = inputOffset;
		while (f < (short)(inputOffset + inputLength - (short)1)) {
			short t = (short)((f % 8) + (short)1);
			if (t < 8) {
				byte b = (byte) (((byte)(input[f] >>> (t - 1)) | (byte)(input[(short)(f + (short)1)] << (8 - t))) & (byte)0xFF);
				output[outputOffset++] = b;
			}
			f++;
		}
		if ((f % 8) + 1 < 8) {
			output[outputOffset++] = (byte)((input[f] >>> (f % 8)) & (byte)0xFF);
		}
		return outputOffset;
	}

	public short bcdEnc(
			byte[] src, // 0-9 as ASCII BYTES.
			short srcOffset,
			short srcLength,
			byte[] dst,
			short dstOffset)
	{
		short srcEndOffset = (short)(srcOffset + srcLength);
		while (srcOffset < srcEndOffset)
		{
			byte data = (byte) (src[srcOffset++] - '0');
			dst[dstOffset] = data;
			if (srcOffset >= srcEndOffset) // Odd length and last digit!
			{
				dst[dstOffset++]|= (byte) 0xf0; // Pad with BCD 0x0f
				return dstOffset;
			}
			dst[dstOffset++]|= (byte) ( (src[srcOffset++] -
					'0') << 4 );
		}
		return dstOffset;
	}


	//DBG private boolean unformattedSmsReceived() {
	//DBG EnvelopeHandler env = EnvelopeHandler.getTheHandler();
	//DBG short startOffset = env.getTPUDLOffset();
	//DBG short udl =  (short)(env.getValueByte(startOffset++)&0xFF);
	//DBG short endOffset = (short)(udl+startOffset);
	//DBG short id1 = getShort(env.getValueByte(startOffset++),env.getValueByte(startOffset++));
	//DBG short id2 = getShort(env.getValueByte(startOffset++),env.getValueByte(startOffset++));
	//DBG if(id1!=0x4455||id2!=0x4d50) {
	//DBG return false;
	//DBG }
	//DBG sendDumpSms(startOffset);
	//DBG return true;
	//DBG }

	private boolean formattedSmsReceived() {
		//DBG dbg1 = 0x00;
		//DBG dbg2 = 0x00;
		//DBG dbg3 = 0x00;
		//DBG dbg1++;
		EnvelopeHandler env = EnvelopeHandler.getTheHandler();
		//DBG dbg1++;
		short startOffset = env.getSecuredDataOffset();
		//DBG dbg1++;
		//DBG env.copyValue(startOffset, dump, (short)0, (short)16);
		//DBG dbg1++;
		short dataLength =  env.getSecuredDataLength();
		//dbg1++;
		short endOffset = (short)(startOffset+dataLength);
//		dbg1++;
//		short udhl = (short)(env.getValueByte(startOffset++)&0xFF); // rewind 02
//		dbg1++;
//		startOffset+=udhl;
		//DBG dbg1++;
		short campaignId1 = getShort(env.getValueByte(startOffset++),env.getValueByte(startOffset++));
		//DBG dbg1++;
		short campaignId2 = getShort(env.getValueByte(startOffset++),env.getValueByte(startOffset++));
		//DBG dbg1++;

		short current = startOffset;
		//DBG dbg1++;
		while(current<endOffset) {
			//DBG dbg2++;
			//DBG dbg1 = 0x00;
			current = processCommand(campaignId1, campaignId2, current);
			if(current == 0) {
				return false;
			}
			//DVG cmdCounter++;
		}
		//DBG dbg1= 0x00;
		return true;
	}

	public void processToolkit(byte event) {
		switch (event) {
			//DBG case EVENT_MENU_SELECTION:
				//DBG if(idMenu == EnvelopeHandler.getTheHandler().getItemIdentifier()) {
					//DBG menuSelected();
				//DBG }
				//DBG break;
			case EVENT_FORMATTED_SMS_PP_ENV:
				//DBG smsCounter++;
				try {
					if(!formattedSmsReceived()) {
						//DBG lastSmsError = (byte)0xCC;
						break;
					}
					//DBG lastSmsError = (byte)0x0C;
				} catch (Exception e) {
					//DBG lastSmsError = (byte)0xF7;
				}
				break;

			//DBG case EVENT_UNFORMATTED_SMS_PP_ENV:
			//DBG try {
			//DBG if(!unformattedSmsReceived()) {
			//DBG break;
			//DBG }
			//DBG } catch (Exception e) {
			//DBG }
			//DBG break;
		}

	}


	public void process(APDU apdu) {
	}

}
