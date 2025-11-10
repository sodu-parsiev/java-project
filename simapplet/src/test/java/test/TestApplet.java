package test;

/*
 * Imported packages
 */

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.JCSystem;
import sim.access.SIMSystem;
import sim.access.SIMView;
import sim.toolkit.*;

public class TestApplet extends Applet implements
		ToolkitInterface, ToolkitConstants {
	// Mandatory variables
	private SIMView gsmFile;
	private ToolkitRegistry reg;

	// Main Menu
	private byte idMenu1;
	private byte[] Menu1;
	private byte[] DoneText;

	private byte[] StatusText;
	private byte[] buffer1;
	private byte[] buffer2;
	private byte[] bufferForShort;

	private short counter1 = 0;
	private short counter2 = 0;
	private short counter3 = 0;

	// Temporary buffer for storing intermediate data and results
	private byte[] tempBuffer;

	private final static byte[] URL = {
		  (byte)'h', (byte)'t', (byte)'t', (byte)'p', (byte)':', (byte)'/', (byte)'/', (byte)'w', (byte)'w', (byte)'w', (byte)'.', (byte)'g', (byte)'o', (byte)'o', (byte)'g', (byte)'l', (byte)'e', (byte)'.', (byte)'c', (byte)'o', (byte)'m'
		};

	public static final byte SERVER_OPERATION       = (byte)0x0F;

	/**
	 * Constructor of the applet
	 */
	public TestApplet() {
		// Get the GSM application reference
		gsmFile = SIMSystem.getTheSIMView();
		// Get the reference of the applet ToolkitRegistry object
		reg = ToolkitRegistry.getEntry();

		tempBuffer = JCSystem.makeTransientByteArray((short) 50,
				JCSystem.CLEAR_ON_RESET);
		/**@todo: Customize your menu titles here*/
		Menu1 = new byte[] { (byte) 'P', (byte) 'u', (byte) 's', (byte) 'h',
				(byte) ' ', (byte) 'm', (byte) 'e', (byte) 'n', (byte) 'u' };
		

		DoneText = new byte[] { (byte) 'D', (byte) 'o', (byte) 'n', (byte) 'e'};
		
																			//3			//4
		StatusText = new byte[] { (byte) 'C', (byte) '1', (byte) ':', (byte) '_' , (byte) '_', (byte) ' ',
															//9			//10
				(byte) 'C', (byte) '2', (byte) ':', (byte) '_' , (byte) '_', (byte) ' ',
															//15		//16
				(byte) 'C', (byte) '3', (byte) ':', (byte) '_' , (byte) '_'};
		
		
		buffer1 = new byte[256];
		buffer2 = new byte[256];
		bufferForShort = new byte[2];
		/*
		for (int i = 0; i < buffer1.length; i++)
			buffer1[i] = (byte)0;
		for (int i = 0; i < buffer2.length; i++)
			buffer2[i] = (byte)0;
			*/
				
		
		// Define the applet Menu Entry
		idMenu1 = reg.initMenuEntry(Menu1, (short) 0, (short) Menu1.length,
				PRO_CMD_SELECT_ITEM, false, (byte) 0, (short) 0);

		// EVENT_FORMATTED_SMS_PP_ENV
		//reg.setEvent(EVENT_UNFORMATTED_SMS_CB);
		//reg.setEvent(EVENT_FORMATTED_SMS_PP_ENV);
		reg.setEvent(EVENT_UNFORMATTED_SMS_PP_ENV);
	}

	/**
	 * Method called by the JCRE at the installation of the applet
	 * @param bArray the byte array containing the AID bytes
	 * @param bOffset the start of AID bytes in bArray
	 * @param bLength the length of the AID bytes in bArray
	 */
	public static void install(byte[] bArray, short bOffset, byte bLength) {
		// Create the Java SIM toolkit applet
		TestApplet StkCommandsExampleApplet = new TestApplet();
		// Register this applet
		StkCommandsExampleApplet.register(bArray, (short) (bOffset + 1),
				(byte) bArray[bOffset]);
	}

	/**
	 * Method called by the SIM Toolkit Framework
	 * @param event the byte representation of the event triggered
	 */
	public void processToolkit(byte event) {
		// Manage the request following the MENU SELECTION event type
		if (event == EVENT_MENU_SELECTION) {
			// Get the selected item
			EnvelopeHandler envHdlr = EnvelopeHandler.getTheHandler();
			byte selectedItemId = envHdlr.getItemIdentifier();

			// Perform the required service following the Menu1 selected item
			if (selectedItemId == idMenu1) {
				menu2Action();
			}
		}
		// Manage the request following the UNFORMATTED SMS PP ENV event type
		// Manage the request following the UNFORMATTED SMS PP UPD event type
		/*
		if ((event == EVENT_UNFORMATTED_SMS_PP_ENV)
				|| (event == EVENT_UNFORMATTED_SMS_PP_UPD)) {
			unformattedSmsDownloadService();
		}
		*/		
		// Manage the request following the Unformatted SMS CB event type		
		if (event == EVENT_UNFORMATTED_SMS_PP_ENV) {			
			counter1++;				
			processSMSEvent();
		}

	}

	
	public void processSMSEvent() {
		EnvelopeHandler envHdlr = EnvelopeHandler.getTheHandler();
		short len = envHdlr.getLength();
		short l2 = envHdlr.getUserDataLength();
		
		
		short TPUDOffset = (short) (envHdlr.getTPUDLOffset() + 1);
		
		byte b1 = envHdlr.getValueByte((short)TPUDOffset);
		byte b2 = envHdlr.getValueByte((short)envHdlr.getTPUDLOffset() );
		
	    if (envHdlr.getValueByte((short)TPUDOffset) != (byte)0xF0) {//FLAG
	    	counter2++;
	    	return;
	    }

	    if (envHdlr.getValueByte((short) (TPUDOffset + 1) ) != (byte)0x10) {//WEB
	    	counter3++;
	    	return;
	    }
	   
	    envHdlr.copyValue((short)(TPUDOffset+2), bufferForShort, (short)0x0000,(short)0x0002);	    	    
	    short urlLenght = readShort(bufferForShort, (short)0);
	    envHdlr.copyValue((short)(TPUDOffset+4), buffer1, (short)0x0000, urlLenght);
	    
	    envHdlr.copyValue((short)(TPUDOffset+4+urlLenght), bufferForShort, (short)0x0000,(short)0x0002);
	    short txtLenght = readShort(bufferForShort, (short)0);	    
	    envHdlr.copyValue((short)(TPUDOffset+6+urlLenght), buffer2, (short)0x0000, txtLenght);	    
	    
	    
	    ProactiveHandler proHdlr = ProactiveHandler.getTheHandler();
		proHdlr.initDisplayText(
				(byte) 0x80,
				DCS_8_BIT_DATA,
				buffer2, 
				(short) 0,
				txtLenght);
		
		byte res = proHdlr.send();
		if (res == 0x0) {			
	        ProactiveHandler proactiveHandler = ProactiveHandler.getTheHandler();
	        proactiveHandler.init(ToolkitConstants.PRO_CMD_LAUNCH_BROWSER, (byte)0x00, ToolkitConstants.DEV_ID_ME);
	        proactiveHandler.appendTLV(ToolkitConstants.TAG_URL, buffer1, (short)0, urlLenght);
	        proactiveHandler.send();        				
		}
	}
	
	
	private short readShort(byte[] buffer, short offset) {
		short res = buffer[offset];
		res = (short)(res << 8);
		short res2 = (short) buffer[ (short)(offset + (short)1)];
		res = (short) (res | res2);			
		return res;
	}
	
	/**
	 * Method called by the JCRE, once selected
	 * @param apdu the incoming APDU object
	 */
	public void process(APDU apdu) {
		// ignore the applet select command dispached to the process
		if (selectingApplet()) {
			return;
		}
	}

	/**
	 * Manage the Menu1 selection
	 */
	private void menu1Action() {
		/**@todo: Replace following sample code with your implementation*/
		// Get the received envelope
		ProactiveHandler proHdlr = ProactiveHandler.getTheHandler();
		
		//ProactiveResponseHandler evtRsp = ProactiveResponseHandler.getTheHandler();

		// Display the "Menu1" message text
		// Initialize the display text command
		proHdlr.initDisplayText(
				(byte) 0x00, 
				DCS_8_BIT_DATA, Menu1, 
				(short) 0,
				(short) (Menu1.length));
		
		byte res = proHdlr.send();
		if (res == 0x0) {
			doSomething();
		}
		return;
	}
	
	
	private void menu2Action() {
		format(StatusText, (short)3, (byte)counter1);
		format(StatusText, (short)9, (byte)counter2);
		format(StatusText, (short)15, (byte)counter3);
		
		ProactiveHandler proHdlr = ProactiveHandler.getTheHandler();
		
		proHdlr.initDisplayText(
				(byte) 0x00, 
				DCS_8_BIT_DATA, StatusText, 
				(short) 0,
				(short) (StatusText.length));
		
		byte res = proHdlr.send();
		if (res == 0x0) {			
		}
		return;
	}	
	
	private void doSomething() {				
        ProactiveHandler proactiveHandler = ProactiveHandler.getTheHandler();
        proactiveHandler.init(ToolkitConstants.PRO_CMD_LAUNCH_BROWSER, (byte)0x00, ToolkitConstants.DEV_ID_ME);
        proactiveHandler.appendTLV(ToolkitConstants.TAG_URL, URL, (short)0, (short)URL.length);
		byte res = proactiveHandler.send();		
		return;
	}

	/**
	 * Method illustrating the use of the Unformatted SMS Data Download event.
	 */
	
	/*
	private void unformattedSmsDownloadService() {
		// Get the recceived envelope
		EnvelopeHandler envHdlr = EnvelopeHandler.getTheHandler();
		ProactiveHandler proHdlr = ProactiveHandler.getTheHandler();

		// TP-UDL byte offset
		short tp_UDLOffset;

		// Clear the temporary data buffer
		Util.arrayFillNonAtomic(tempBuffer, (short) 0,
				(short) tempBuffer.length, (byte) 0x00);

		// Get TP-UDL byte offset
		tp_UDLOffset = envHdlr.getTPUDLOffset();

		// Store TP-UDL byte value in tempBuffer[0]
		tempBuffer[0] = envHdlr.getValueByte(tp_UDLOffset);

		// Copy TP-UD (located at TP-UDL+1) in tempBuffer after length byte
		envHdlr.copyValue((short) (tp_UDLOffset + 1), tempBuffer, (short) 1,
				tempBuffer[0]);

		// Display the data recieved
		proHdlr.initDisplayText((byte) 0, DCS_8_BIT_DATA, tempBuffer,
				(short) 1, (short) tempBuffer[0]);
		proHdlr.send();
		return;
	}
	*/
	
	private void format(byte[] dst, short dstOffset, byte value) {
		short i = 0;
		byte b = value;
		b = (byte)(b&(byte)0xF0);
		b = (byte)(b>>4);
		b = (byte)(b&(byte)0x0F);
		if (b < 10)
			b += 48;
		else
			b += 55;
		dst[(byte)(dstOffset+(i*2))] = b;
		//-------------------
		b = value;
		b = (byte)(b&(byte)0x0F);
		if (b < 10)
			b += 48;
		else
			b += 55;			
		dst[(byte)(dstOffset+(i*2)+1)] = b;
	}  	
}
