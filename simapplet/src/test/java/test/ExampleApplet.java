/**
 * Example of Toolkit Applet
 */

package test;

import sim.toolkit.*;
import sim.access.*;
import javacard.framework.*;


public class ExampleApplet extends javacard.framework.Applet implements ToolkitInterface, ToolkitConstants{

	public static final byte MY_INSTRUCTION          = (byte)0x46;
	public static final byte SERVER_OPERATION        = (byte)0x0F;
	public static final byte CMD_QUALIFIER           = (byte)0x80;
	public static final byte EXIT_REQUESTED_BY_USER  = (byte)0x10;
	private byte[] menuEntry =    {(byte)'S',(byte)'e',(byte)'r',(byte)'v',(byte)'i',(byte)'c',
			(byte)'e', (byte)'1'};
	private byte[] menuTitle=    {(byte)'M',(byte)'y',(byte)'M',(byte)'e',(byte)'n' ,(byte)'u'};
	private byte[] item1 =        {(byte)'I',(byte)'T',(byte)'E',(byte)'M',(byte)'1' };
	private byte[] item2 =        {(byte)'I',(byte)'T',(byte)'E',(byte)'M',(byte)'2' };
	private byte[] item3 =        {(byte)'I',(byte)'T',(byte)'E',(byte)'M',(byte)'3' };
	private byte[] item4 =        {(byte)'I',(byte)'T',(byte)'E',(byte)'M',(byte)'4' };
	private Object[] ItemList =   { item1, item2, item3, item4 };
	private byte[] textDText =    {(byte)'H',(byte)'e',(byte)'l',(byte)'l',(byte)'o',(byte)' ',
			(byte)'w',(byte)'o',(byte)'r',(byte)'l',(byte)'d',(byte)'2'};
	private byte[] textGInput =    {(byte)'Y',(byte)'o',(byte)'u',(byte)'r',(byte)' ',(byte)'n',
			(byte)'a',(byte)'m',(byte)'e',(byte)'?'};

	private byte[]  baGSMAID =    {(byte)0xA0,(byte)0x00,(byte)0x00,(byte)0x00,(byte)0x09,(byte)0x00,(byte)0x01};
	private ToolkitRegistry reg;
	private SIMView gsmFile;
	private byte buffer[] = new byte[10];
	private byte itemId;
	private byte result;
	private boolean repeat;

	/**
	 * Constructor of the applet
	 */
	public ExampleApplet() {


		// get the GSM application reference
		gsmFile = SIMSystem.getTheSIMView();

		// register to the SIM Toolkit Framework
		reg = ToolkitRegistry.getEntry();

		// Define the applet Menu Entry and register to the EVENT_MENU_SELECTION
		itemId = reg.initMenuEntry(menuEntry, (short)0x0000, (short)menuEntry.length,
				PRO_CMD_DISPLAY_TEXT, false, (byte) 0x00, (short) 0x0000);
		// register to the EVENT_UNFORMATTED_SMS_PP_ENV
		reg.setEvent(EVENT_UNFORMATTED_SMS_PP_ENV);
	}

	/**
	 * Method called by the JCRE at the installation of the applet
	 */
	public static void install(byte bArray[], short bOffset, byte bLength) {
		ExampleApplet applet = new ExampleApplet ();
		applet.register();
	}

	/**
	 * Method called by the GSM Framework
	 */
	public Shareable getShareableInterfaceObject ( AID clientAID, byte parameter)
	{
		if (parameter == (byte) 0x00)
		{
			if (clientAID.partialEquals(baGSMAID, (byte) 0x00, (byte) baGSMAID.length))
				return ((Shareable) this);
		}
		return(null);
	}

	/**
	 * Method called by the SIM Toolkit Framework
	 */
	public void processToolkit(byte event) {

		// get the handler references
		EnvelopeHandler          envHdlr = EnvelopeHandler.getTheHandler();
		ProactiveHandler         proHdlr = ProactiveHandler.getTheHandler();
		ProactiveResponseHandler rspHdlr;

		switch(event) {
			case EVENT_MENU_SELECTION:
				// Prepare the Select Item proactive command
				proHdlr.init(PRO_CMD_SELECT_ITEM,(byte)0x00,DEV_ID_ME);
				// Append the Menu Title
				proHdlr.appendTLV((byte) (TAG_ALPHA_IDENTIFIER | TAG_SET_CR),
						menuTitle,(short)0x0000,(short)menuTitle.length);
				// add all the Item
				for (short i=(short) 0x0000; i<(short) 0x0004; i++) {
					proHdlr.appendTLV((byte) (TAG_ITEM | TAG_SET_CR),(byte) (i+1),
							(byte[])ItemList[i],(short) 0x0000,
							(short)((byte[])ItemList[i]).length);
				}
				// ask the SIM Toolkit Framework to send the proactive command and check the result
				if ((result = proHdlr.send()) == RES_CMD_PERF){
					rspHdlr = ProactiveResponseHandler.getTheHandler();
					// SelectItem response handling
					switch (rspHdlr.getItemIdentifier()) {
						case 1:
						case 2:
						case 3: // DisplayText
							proHdlr.init(PRO_CMD_DISPLAY_TEXT, CMD_QUALIFIER,
									DEV_ID_DISPLAY);
							proHdlr.appendTLV((byte)(TAG_TEXT_STRING| TAG_SET_CR), DCS_8_BIT_DATA,
									textDText,(short)0x0000, (short)textDText.length);
							proHdlr.send();
							break;
						case 4: // Ask the user to enter data and display it
							do {
								repeat = false;
								try {

									// GetInput asking the users name
									proHdlr.initGetInput((byte)0x01, DCS_8_BIT_DATA, textGInput,(byte)0x00,
											(short)textGInput.length,(short)0x0001,(short)0x0002);
									proHdlr.send();

									// display the entered text
									rspHdlr.copyTextString(textDText,(short)0x0000);
									proHdlr.initDisplayText((byte)0x00,DCS_8_BIT_DATA, textDText,
											(short)0x0000,(short) textDText.length);
									proHdlr.send();
								}
								catch (ToolkitException MyException) {
									if (MyException.getReason() == ToolkitException.UNAVAILABLE_ELEMENT) {
										if (rspHdlr.getGeneralResult() != EXIT_REQUESTED_BY_USER)
											repeat = true;
										break;
									}
								}
							}
							while (repeat);
							break;
					}
				}
				break;

			case EVENT_UNFORMATTED_SMS_PP_ENV:
				// get the offset of the instruction in the TP-UD field
				short TPUDOffset = (short) (envHdlr.getTPUDLOffset() + SERVER_OPERATION);

				// start the action requested by the server
				switch (envHdlr.getValueByte((short)TPUDOffset) ) {
					case 0x41 : // Update of a gsm file
						// get the data from the received SMS
						envHdlr.copyValue((short)(TPUDOffset+1),buffer, (short)0x0000,(short)0x0003);
						// write these data in the EFpuct
						gsmFile.select(SIMView.FID_DF_GSM);
						gsmFile.select(SIMView.FID_EF_PUCT);
						gsmFile.updateBinary((short)0x0000,buffer,(short)0x0000,(short)0x0003);

						break;

					case 0x36 : // change the MenuTitle for the SelectItem
						envHdlr.copyValue((short)(TPUDOffset+1), menuTitle,(short)0x0000,(short)0x0006);
						break;
				}
				break;
		}

	}

	/**
	 * Method called by the JCRE, once selected
	 */
	public void process(APDU apdu) {
		// Handle the Select AID apdu
		if (selectingApplet()) return;

		switch(apdu.getBuffer()[1]) {
			// specific APDU for this applet to configure the MenuTitle from SelectItem
			case (byte)MY_INSTRUCTION:
				if (apdu.setIncomingAndReceive()>(short)0) {
					Util.arrayCopy(apdu.getBuffer(),(short)0x0005,menuTitle,(short)0x0000,
							(short)0x0006);
				}
				break;
			default:
				ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
		}
	}
}
