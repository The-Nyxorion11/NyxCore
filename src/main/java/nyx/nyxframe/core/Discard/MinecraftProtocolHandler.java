package nyx.nyxframe.core.Discard;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import nyx.nyxframe.utils.ProtocolUtils;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class MinecraftProtocolHandler extends SimpleChannelInboundHandler<ByteBuf> {

    private enum State {
        HANDSHAKE,
        STATUS,
        LOGIN,
        CONFIGURATION
    }

    private State state = State.HANDSHAKE;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ByteBuf frame) {
        int packetId = ProtocolUtils.readVarInt(frame);

        switch (state) {
            case HANDSHAKE -> handleHandshake(ctx, packetId, frame);
            case STATUS -> handleStatus(ctx, packetId, frame);
            case LOGIN -> handleLogin(ctx, packetId, frame);
            case CONFIGURATION -> handleConfiguration(ctx, packetId, frame);
        }
    }

    private void handleHandshake(ChannelHandlerContext ctx, int id, ByteBuf frame) {
        if (id != 0x00) {
            ctx.close();
            return;
        }

        int protocolVersion = ProtocolUtils.readVarInt(frame);
        String serverAddress = ProtocolUtils.readString(frame);
        int serverPort = frame.readUnsignedShort();
        int nextState = ProtocolUtils.readVarInt(frame);

        switch (nextState) {
            case 1 -> state = State.STATUS;
            case 2 -> state = State.LOGIN;
            default -> ctx.close();
        }
    }

    private void handleStatus(ChannelHandlerContext ctx, int id, ByteBuf frame) {
        if (id == 0x00) {
            sendStatusResponse(ctx);
        } else if (id == 0x01) {
            if (frame.readableBytes() < 8) {
                ctx.close();
                return;
            }
            long timestamp = frame.readLong();
            sendPong(ctx, timestamp);
        } else {
            ctx.close();
        }
    }

    private void handleLogin(ChannelHandlerContext ctx, int id, ByteBuf frame) {
        if (id == 0x00) {
            String username = ProtocolUtils.readString(frame);
            if (frame.readableBytes() < 16) {
                ctx.close();
                return;
            }
            UUID uuid = ProtocolUtils.readUUID(frame);
            System.out.println("new Player: " + username + " (" + uuid + ")");
            sendLoginSuccess(ctx, uuid, username);
        } else if (id == 0x03) {
            // Login Acknowledged (falta pasar a Configuration)
            state = State.CONFIGURATION;
            sendFinishConfiguration(ctx);
        } else {
            ctx.close();
        }
    }

    private void handleConfiguration(ChannelHandlerContext ctx, int id, ByteBuf frame) {
        if (id == 0x03) {
            // Acknowledge Finish Configuration  (next step o que sea bien chimba va el start)
            frame.skipBytes(frame.readableBytes());
        }
    }

    private void sendStatusResponse(ChannelHandlerContext ctx) {
        String json = "{\"version\":{\"name\":\"1.21.1\",\"protocol\":767},\"players\":{\"max\":20,\"online\":0},\"description\":{\"text\":\"server test\"}}";
        byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);

        ByteBuf payload = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(payload, 0x00);
        ProtocolUtils.writeVarInt(payload, jsonBytes.length);
        payload.writeBytes(jsonBytes);
        ctx.writeAndFlush(payload);
    }

    private void sendPong(ChannelHandlerContext ctx, long timestamp) {
        ByteBuf payload = ctx.alloc().buffer(9);
        ProtocolUtils.writeVarInt(payload, 0x01);
        payload.writeLong(timestamp);
        ctx.writeAndFlush(payload);
    }

    private void sendLoginSuccess(ChannelHandlerContext ctx, UUID uuid, String username) {
        ByteBuf payload = ctx.alloc().buffer();
        ProtocolUtils.writeVarInt(payload, 0x02);
        payload.writeLong(uuid.getMostSignificantBits());
        payload.writeLong(uuid.getLeastSignificantBits());
        ProtocolUtils.writeString(payload, username);
        ProtocolUtils.writeVarInt(payload, 0x00);
        payload.writeBoolean(false);

        ctx.writeAndFlush(payload);
    }


    private void sendFinishConfiguration(ChannelHandlerContext ctx) {
        ByteBuf payload = ctx.alloc().buffer(2);
        ProtocolUtils.writeVarInt(payload, 0x03);
        ctx.writeAndFlush(payload);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
