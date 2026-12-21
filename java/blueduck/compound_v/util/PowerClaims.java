package blueduck.compound_v.util;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** World-saved record of which players hold which (capped) power. Keys are potion registry names. */
public class PowerClaims extends WorldSavedData {
    private static final String DATA_NAME = "compound_v_power_claims";
    private final Map<String, Map<UUID, Long>> claims = new HashMap<String, Map<UUID, Long>>();

    public PowerClaims() {
        super(DATA_NAME);
    }

    /** Required by MapStorage (it creates the instance through this constructor). */
    public PowerClaims(String name) {
        super(name);
    }

    public static PowerClaims get(MinecraftServer server) {
        World overworld = server.getWorld(0);
        MapStorage storage = overworld.getMapStorage();
        PowerClaims data = (PowerClaims) storage.getOrLoadData(PowerClaims.class, DATA_NAME);
        if (data == null) {
            data = new PowerClaims();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.claims.clear();
        NBTTagList list = tag.getTagList("claims", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            String id = entry.getString("power");
            Map<UUID, Long> holders = new HashMap<UUID, Long>();
            NBTTagList holderList = entry.getTagList("holders", 10);
            for (int j = 0; j < holderList.tagCount(); j++) {
                NBTTagCompound h = holderList.getCompoundTagAt(j);
                try {
                    holders.put(UUID.fromString(h.getString("uuid")), h.getLong("seen"));
                } catch (IllegalArgumentException ignored) {
                    // skip a broken entry
                }
            }
            if (!id.isEmpty() && !holders.isEmpty()) {
                this.claims.put(id, holders);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, Map<UUID, Long>> e : this.claims.entrySet()) {
            if (e.getValue().isEmpty()) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("power", e.getKey());
            NBTTagList holderList = new NBTTagList();
            for (Map.Entry<UUID, Long> h : e.getValue().entrySet()) {
                NBTTagCompound ht = new NBTTagCompound();
                ht.setString("uuid", h.getKey().toString());
                ht.setLong("seen", h.getValue());
                holderList.appendTag(ht);
            }
            entry.setTag("holders", holderList);
            list.appendTag(entry);
        }
        tag.setTag("claims", list);
        return tag;
    }

    public int holderCount(String power) {
        Map<UUID, Long> holders = this.claims.get(power);
        return holders == null ? 0 : holders.size();
    }

    public boolean holds(String power, UUID player) {
        Map<UUID, Long> holders = this.claims.get(power);
        return holders != null && holders.containsKey(player);
    }

    public void claim(String power, UUID player, long epochDay) {
        Map<UUID, Long> holders = this.claims.get(power);
        if (holders == null) {
            holders = new HashMap<UUID, Long>();
            this.claims.put(power, holders);
        }
        holders.put(player, epochDay);
        this.markDirty();
    }

    public void release(String power, UUID player) {
        Map<UUID, Long> holders = this.claims.get(power);
        if (holders != null && holders.remove(player) != null) {
            if (holders.isEmpty()) {
                this.claims.remove(power);
            }
            this.markDirty();
        }
    }

    public void releaseAll(UUID player) {
        boolean changed = false;
        for (Map<UUID, Long> holders : this.claims.values()) {
            if (holders.remove(player) != null) {
                changed = true;
            }
        }
        for (String key : new ArrayList<String>(this.claims.keySet())) {
            if (this.claims.get(key).isEmpty()) {
                this.claims.remove(key);
            }
        }
        if (changed) {
            this.markDirty();
        }
    }

    public Set<String> powersHeldBy(UUID player) {
        Set<String> held = new HashSet<String>();
        for (Map.Entry<String, Map<UUID, Long>> e : this.claims.entrySet()) {
            if (e.getValue().containsKey(player)) {
                held.add(e.getKey());
            }
        }
        return held;
    }

    public void touch(UUID player, long epochDay) {
        boolean changed = false;
        for (Map<UUID, Long> holders : this.claims.values()) {
            if (holders.containsKey(player)) {
                holders.put(player, epochDay);
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
        }
    }

    public void expireStale(long epochDay, int expiryDays) {
        if (expiryDays <= 0) {
            return;
        }
        boolean changed = false;
        for (Map<UUID, Long> holders : this.claims.values()) {
            List<UUID> stale = new ArrayList<UUID>();
            for (Map.Entry<UUID, Long> h : holders.entrySet()) {
                if (epochDay - h.getValue() > expiryDays) {
                    stale.add(h.getKey());
                }
            }
            for (UUID u : stale) {
                holders.remove(u);
                changed = true;
            }
        }
        for (String key : new ArrayList<String>(this.claims.keySet())) {
            if (this.claims.get(key).isEmpty()) {
                this.claims.remove(key);
            }
        }
        if (changed) {
            this.markDirty();
        }
    }
}
