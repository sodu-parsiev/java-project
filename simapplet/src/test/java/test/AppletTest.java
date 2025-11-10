package test;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.octomobi.OctoMobiApplet;
import sim.toolkit.EnvelopeHandler;
import sim.toolkit.ProactiveHandler;
import sim.toolkit.ProactiveResponseHandler;
import sim.toolkit.ToolkitRegistry;

import static org.mockito.Mockito.*;
import static sim.toolkit.ToolkitConstants.EVENT_MENU_SELECTION;
import static sim.toolkit.ToolkitConstants.EVENT_UNFORMATTED_SMS_PP_ENV;

// Soft assertions

// Optional (for specific cases)

public class AppletTest {
    OctoMobiApplet applet;
    final EnvelopeHandler envelopeHandler = mock(EnvelopeHandler.class);
    final ProactiveHandler proactiveHandler = mock(ProactiveHandler.class);
    final ProactiveResponseHandler proactiveResponseHandler = mock(ProactiveResponseHandler.class);
    final ToolkitRegistry toolkitRegistry = mock(ToolkitRegistry.class);

    final EnvelopeMock envelopeMock = new EnvelopeMock();
    final ProactiveMock proactiveMock = new ProactiveMock();

    final ProactiveResponseMock proactiveResponseMock = proactiveMock.getResponseMock();


    private void setupEnvelopeHandler() {
        Mockito.reset(envelopeHandler);
        envelopeMock.clear();
        when(envelopeHandler.getTPUDLOffset()).thenAnswer(answer -> envelopeMock.getTPUDLOffset());
        when(envelopeHandler.getItemIdentifier()).thenAnswer(answer -> envelopeMock.getItemIdentifier());
        when(envelopeHandler.getValueByte(anyShort()))
                .thenAnswer(answer -> envelopeMock.getValueByte(answer.getArgument(0)));

        when(envelopeHandler.copyValue(
                anyShort(),
                any(byte[].class),
                anyShort(),
                anyShort()
        )).thenAnswer(answer -> envelopeMock.copyValue(
                        answer.getArgument(0),
                        answer.getArgument(1),
                        answer.getArgument(2),
                        answer.getArgument(3)));
    }

    private void setupProactiveResponseHandler() {
        Mockito.reset(proactiveResponseHandler);
        proactiveResponseMock.clear();
        when(proactiveResponseHandler.getItemIdentifier()).thenAnswer(answer -> proactiveResponseMock.getItemIdentifier());
    }

    private void setupToolkitRegistry() {
        Mockito.reset(toolkitRegistry);
        when(toolkitRegistry.initMenuEntry(any(), anyShort(), anyShort(), anyByte(), anyBoolean(), anyByte(), anyShort())).thenReturn(EnvelopeMock.ITEM_IDENTIFIER);
        Mockito.doNothing().when(toolkitRegistry).setEvent(anyByte());
    }

    private void setupProactiveHandler() {
        Mockito.reset(proactiveHandler);
        proactiveMock.clear();
        Mockito.doAnswer(answer -> { proactiveMock.init(
                answer.getArgument(0),
                answer.getArgument(1),
                answer.getArgument(2)
        ); return null; }).when(proactiveHandler).init(anyByte(),anyByte(), anyByte());

        Mockito.doAnswer(answer-> {
            proactiveMock.appendTLV(
                    answer.getArgument(0),
                    answer.getArgument(1),
                    answer.getArgument(2),
                    answer.getArgument(3)
            ); return null;
        }).when(proactiveHandler).appendTLV(anyByte(),any(byte[].class),anyShort(),anyShort());

        Mockito.doAnswer(answer-> {
            proactiveMock.appendTLV(
                    answer.getArgument(0),
                    answer.getArgument(1),
                    answer.getArgument(2),
                    answer.getArgument(3),
                    answer.getArgument(4)
            ); return null;
        }).when(proactiveHandler).appendTLV(anyByte(),anyByte(),any(byte[].class),anyShort(),anyShort());

        Mockito.doAnswer(answer-> {
            proactiveMock.appendTLV(
                    answer.getArgument(0),
                    answer.getArgument(1),
                    answer.getArgument(2)
            ); return null;
        }).when(proactiveHandler).appendTLV(anyByte(),anyByte(),anyByte());

        Mockito.doAnswer(answer-> {
            proactiveMock.appendTLV(
                    answer.getArgument(0),
                    answer.getArgument(1)
            ); return null;
        }).when(proactiveHandler).appendTLV(anyByte(),anyByte());

        Mockito.doAnswer(answer-> {
            proactiveMock.initDisplayText(
                    answer.getArgument(0),
                    answer.getArgument(1),
                    answer.getArgument(2),
                    answer.getArgument(3),
                    answer.getArgument(4)
            ); return null;
        }).when(proactiveHandler).initDisplayText(anyByte(), anyByte(), any(byte[].class), anyShort(),anyShort());

        Mockito.doAnswer(answer-> {
            proactiveMock.send();
            return null;
        }).when(proactiveHandler).send();

    }
    @BeforeEach
    public void setUp() {

        setupToolkitRegistry();
        setupEnvelopeHandler();
        setupProactiveHandler();
        setupProactiveResponseHandler();

    }


    private void invokeWithStaticMock(Runnable callable) {
        try ( MockedStatic<OctoMobiApplet> omias = Mockito.mockStatic(OctoMobiApplet.class)) {
            try (
                    MockedStatic<ProactiveResponseHandler> proas = Mockito.mockStatic(ProactiveResponseHandler.class)
            ) {
                try (
                        MockedStatic<ProactiveHandler> pros = Mockito.mockStatic(ProactiveHandler.class)
                ) {
                    try (
                            MockedStatic<EnvelopeHandler> es = Mockito.mockStatic(EnvelopeHandler.class)
                    ) {
                        try (MockedStatic<ToolkitRegistry> trs = Mockito.mockStatic(ToolkitRegistry.class)) {


                            omias.when(OctoMobiApplet::getTemporaryByteArray).thenReturn(new byte[OctoMobiApplet.TMP_BUFFER_SIZE]);
                            pros.when(ProactiveHandler::getTheHandler).thenReturn(proactiveHandler);
                            es.when(EnvelopeHandler::getTheHandler)
                                    .thenReturn(envelopeHandler);
                            proas.when(ProactiveResponseHandler::getTheHandler).thenReturn(proactiveResponseHandler);
                            trs.when(ToolkitRegistry::getEntry).thenReturn(toolkitRegistry);

                            callable.run();

                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }
            }
        }
    }

    public static byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i+1), 16));
        }
        return data;
    }
    @Test
    @Disabled
    public void initTest() {
        this.invokeWithStaticMock(() -> {
            //String data2 = "0270000102030401003204420435043a044104420020043d043000200440043e04430441044c0441043a043e043c044c00200467a641a6510446046301001200730065006e006400200073006d0073003f02053136343830010009535441525420425344";
            //String data2 = "02700001020304010084099309af09bc09be09b2099f09a809c709b0002009b9099f002009b809c709b20020098509ab09be09b009c7002009b809be098709a1002009ac09be0987002009b809be098709a1002009ab09cd09b009bf099c0020099509bf09a809c109a8002009e709ea002c09eb09e609e60020099f09be099509be0020099b09be09a109bc09c705001c687474703a2f2f6164636f72652e636c69636b2f4f624a7233414168";
            String data3 = "44554d50053235303132";
            OctoMobiApplet applet = new OctoMobiApplet();
            envelopeMock.setBuffer(hexStringToByteArray(data3));
            applet.processToolkit(EVENT_UNFORMATTED_SMS_PP_ENV);
            proactiveResponseMock.itemIdentifier = 1;
            applet.processToolkit(EVENT_MENU_SELECTION);
        });

    }


}
