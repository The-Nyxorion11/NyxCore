package nyx.nyxframe.core.Discard;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.ReferenceCountUtil;
import nyx.nyxframe.utils.ProtocolUtils;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class DiscardServerHandler extends ChannelInboundHandlerAdapter {

    private int state = 0;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        ByteBuf in = (ByteBuf) msg;
        try {
            while (in.isReadable()) {
                int length = ProtocolUtils.readVarInt(in);
                int id = ProtocolUtils.readVarInt(in);

                if (state == 0) {
                    if (id == 0x00) {
                        int protocolVersion = ProtocolUtils.readVarInt(in);
                        String serverAddress = ProtocolUtils.readString(in);
                        int serverPort = in.readUnsignedShort();
                        int nextState = ProtocolUtils.readVarInt(in);

                        this.state = nextState;
                    }

                } else if (state == 1) {
                    if (id == 0x00) {

                        response(ctx);
                    } else if (id == 0x01) {

                        long timestamp = in.readLong();
                        sendPong(ctx, timestamp);
                    }

                } else if (state == 2) {
                    if (id == 0x00) {
                        String username = ProtocolUtils.readString(in);
                        UUID uuid = ProtocolUtils.readUUID(in);
                        System.out.println("new Player: " + username);

                        //for this moment the login is offline (not microsoft)
                        sendLoginSuccess(ctx, uuid, username);

                    }
                }
            }
        } finally {
            ReferenceCountUtil.release(msg);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }

    //for test!!!!!!!
    private void response(ChannelHandlerContext ctx) {
        //single test!!!!!!!!!!
        String json = "{\"version\":{\"name\":\"1.21.1\",\"protocol\":767},\"players\":{\"max\":20,\"online\":0},\"description\":{\"text\":\"serever test\"}}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);

        ByteBuf payload = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(payload, 0x00);
        ProtocolUtils.writeVarInt(payload, jsonBytes.length);
        payload.writeBytes(jsonBytes);

        ByteBuf packet = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(packet, payload.readableBytes());
        packet.writeBytes(payload);

        payload.release();
        ctx.writeAndFlush(packet);
    }

    private void sendPong(ChannelHandlerContext ctx, long timestamp) {
        ByteBuf packet = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(packet, 9);
        ProtocolUtils.writeVarInt(packet, 0x01);
        packet.writeLong(timestamp);
        ctx.writeAndFlush(packet);
    }

    private void sendLoginSuccess(ChannelHandlerContext ctx, UUID uuid, String username) {
        ByteBuf packet = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(packet, 0x02);
        packet.writeLong(uuid.getMostSignificantBits());
        packet.writeLong(uuid.getLeastSignificantBits());
        ProtocolUtils.writeString(packet, username);
        ProtocolUtils.writeVarInt(packet, 0x00);
        packet.writeBoolean(true);

        ByteBuf framedPacket = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(framedPacket, packet.readableBytes());
        framedPacket.writeBytes(packet);
        packet.release();

        ctx.writeAndFlush(framedPacket);
    }


}
