package nyx.nyxframe.core.Discard;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import nyx.nyxframe.utils.ProtocolUtils;

public class VarIntFrameEncoder extends ChannelOutboundHandlerAdapter {

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
        if (!(msg instanceof ByteBuf payload)) {
            ctx.write(msg, promise);
            return;
        }

        try {
            ByteBuf framed = ctx.alloc().buffer(5 + payload.readableBytes());
            ProtocolUtils.writeVarInt(framed, payload.readableBytes());
            framed.writeBytes(payload);
            ctx.write(framed, promise);
        } finally {
            payload.release();
        }
    }
}
