package com.octomobi.backend.service.session.task.impl;

import com.octomobi.backend.service.crypt.SrpAttributes;
import com.octomobi.backend.service.session.SessionState;
import com.octomobi.backend.service.session.task.SessionTask;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.nio.ByteBuffer;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Slf4j
public class ReplyTask extends SessionTask {

    private final @NonNull String receivedBuffer;

    private static final Set<Short>  OK_SW_LIST = Set.of((short)0x9000, (short)0x6101);

    public ReplyTask(
            int sessionId,
            @NonNull String msisdn,
            @NonNull String message
            ) {
        super(sessionId, msisdn);
        this.receivedBuffer = message;
    }

    @Override
    protected Optional<SessionState> run() {
        prolongSession();
        Map.Entry<ByteBuffer, SrpAttributes> receivedPacket = getThreadPoolData()
                .getEncdec()
                .smsToRsp(
                        ByteBuffer.wrap(HexFormat.of().parseHex(receivedBuffer))
                                .asReadOnlyBuffer(),
                        getSession().getScp());

        SrpAttributes recAttr = receivedPacket.getValue();
        getSession().setLastReceivedCntr(recAttr.cntr());
        getSession().setLastScStatus(recAttr.sc());
        ByteBuffer respData = receivedPacket.getKey().asReadOnlyBuffer();
        if(recAttr.sc()!=0x00) {
            if(recAttr.sc() == 0x02) {
                log.warn("invalid counter, possible response on dup message");
                return Optional.empty();
            }
            return Optional.of(SessionState.FINISHED_ERR_INVALID_SC);
        }
        byte cmdCount = respData.get();
        short swResult = respData.getShort();
        getSession().setLastSWStatus(swResult);

        if(!OK_SW_LIST.contains(swResult)) {
            return Optional.of(SessionState.FINISHED_ERR_INVALID_SW);
        }
        long cntr = getSession().getLastUsedCntr();
        if(cntr > recAttr.cntr()) {
            log.warn("duplicate message expected {} actual {}", cntr, recAttr.cntr());
            return Optional.empty();
        }
        if(cntr < recAttr.cntr()) {
            return Optional.of(SessionState.FINISHED_ERR_INVALID_CNTR);
        }
        getSession().setLastUsedCntr(cntr+1);
        Optional<String> command = getSession().getNextCommand();
        if(command.isEmpty()) {
            return Optional.of(SessionState.FINISHED_OK) ;
        }
        sendCommand(command.get());
        return Optional.empty();
    }
}
