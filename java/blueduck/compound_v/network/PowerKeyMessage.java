package blueduck.compound_v.network;

import blueduck.compound_v.util.PowerDispatcher;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client -> server: state of the power key.
 * One message replaces the four C2S packets of the original mod (push / held / release / scroll).
 */
public class PowerKeyMessage implements IMessage {
    public static final byte PUSH = 0;
    public static final byte HELD = 1;
    public static final byte RELEASE = 2;
    public static final byte SCROLL = 3;

    private byte action;
    private int data;

    public PowerKeyMessage() {
    }

    public PowerKeyMessage(byte action, int data) {
        this.action = action;
        this.data = data;
    }

    public PowerKeyMessage(byte action) {
        this(action, 0);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = buf.readByte();
        this.data = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeInt(this.data);
    }

    public static class Handler implements IMessageHandler<PowerKeyMessage, IMessage> {
        @Override
        public IMessage onMessage(final PowerKeyMessage msg, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    PowerDispatcher.dispatch(player, msg.action, msg.data);
                }
            });
            return null;
        }
    }
}
