package blueduck.compound_v.network;

import blueduck.compound_v.util.PowerDispatcher;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client -> server: state of a power key.
 * {@code target} is the potion id of the power the key belongs to, or -1 for the common power key, which
 * drives every power that has no key of its own ({@code excluded} lists the ones that do).
 */
public class PowerKeyMessage implements IMessage {
    public static final byte PUSH = 0;
    public static final byte HELD = 1;
    public static final byte RELEASE = 2;
    public static final byte SCROLL = 3;

    private byte action;
    private int data;
    private int target = -1;
    private int[] excluded = new int[0];

    public PowerKeyMessage() {
    }

    public PowerKeyMessage(byte action, int data, int target, int[] excluded) {
        this.action = action;
        this.data = data;
        this.target = target;
        this.excluded = excluded == null ? new int[0] : excluded;
    }

    public PowerKeyMessage(byte action, int data) {
        this(action, data, -1, null);
    }

    public PowerKeyMessage(byte action) {
        this(action, 0, -1, null);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = buf.readByte();
        this.data = buf.readInt();
        this.target = buf.readInt();
        int n = Math.min(64, Math.max(0, buf.readByte()));
        this.excluded = new int[n];
        for (int i = 0; i < n; i++) {
            this.excluded[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeInt(this.data);
        buf.writeInt(this.target);
        int n = Math.min(64, this.excluded.length);
        buf.writeByte(n);
        for (int i = 0; i < n; i++) {
            buf.writeInt(this.excluded[i]);
        }
    }

    public static class Handler implements IMessageHandler<PowerKeyMessage, IMessage> {
        @Override
        public IMessage onMessage(final PowerKeyMessage msg, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    PowerDispatcher.dispatch(player, msg.action, msg.data, msg.target, msg.excluded);
                }
            });
            return null;
        }
    }
}
