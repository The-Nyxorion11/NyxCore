package nyx.nyxframe.core.Discard;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import nyx.nyxframe.utils.ProtocolUtils;

import java.util.List;

public class VarIntFrameDecoder extends ByteToMessageDecoder {

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        in.markReaderIndex();


        if (!canReadVarInt(in)) {
            in.resetReaderIndex();
            return;
        }

        int length = ProtocolUtils.readVarInt(in);
        if (length <= 0 || length > 2_097_152) {
            ctx.close();
            return;
        }

        if (in.readableBytes() < length) {
            in.resetReaderIndex();
            return;
        }

        out.add(in.readRetainedSlice(length));
    }

    private boolean canReadVarInt(ByteBuf buf) {
        int readable = buf.readableBytes();
        for (int i = 0; i < Math.min(readable, 5); i++) {
            byte b = buf.getByte(buf.readerIndex() + i);
            if ((b & 0x80) == 0) {
                return true;
            }
        }
        return readable >= 5;
    }
}
