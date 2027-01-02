package me.imaginary.premium;

import org.bukkit.entity.Player;

/** Executes only explicitly allow-listed NPC actions on the server thread. */
public final class NPCActionExecutor {
    public record Result(boolean accepted, String message) {}
    private final NPCManager manager;

    public NPCActionExecutor(NPCManager manager) { this.manager = manager; }

    public Result execute(Player owner, AIIntentParser.Intent intent) {
        if (!manager.hasNPC(owner)) return new Result(false, "Pehle /imaginary spawn random chalao.");
        boolean ok;
        String name = manager.getNPC(owner).getName();
        switch (intent.action()) {
            case STOP -> { ok = manager.stop(owner); return result(ok, name + ": Theek hai, yahin rukta hoon."); }
            case FOLLOW -> { ok = manager.follow(owner); return result(ok, name + ": Tumhare peeche aa raha hoon."); }
            case COME -> { ok = manager.comeHere(owner); return result(ok, name + ": Aa raha hoon!"); }
            case LOOK -> { ok = manager.lookAtOwner(owner); return result(ok, name + ": Tumhari taraf dekh raha hoon."); }
            case WOODCUT -> { ok = manager.startWoodcut(owner); return result(ok, name + ": Paas ka log dhoondh kar kaatne ja raha hoon."); }
            case MINE_ORE -> { ok = manager.startMining(owner); return result(ok, name + ": Paas ka ore dhoondh raha hoon."); }
            case FARM_CROPS -> { ok = manager.startFarming(owner); return result(ok, name + ": Mature crops dhoondh raha hoon."); }
            case BUILD_HOUSE -> { ok = manager.buildHouse(owner); return result(ok, name + ": Shelter banane ke liye inventory check kar raha hoon."); }
            case BUILD_TRAP -> { ok = manager.buildTrap(owner); return result(ok, name + ": Nearby hostile mob ke paas trap lagane ki koshish kar raha hoon."); }
            case CRAFT_BASIC -> { ok = manager.craftBasic(owner); return result(ok, name + ": Available materials se basic recipe craft kar raha hoon."); }
            case DEFEND -> { ok = manager.defendOwner(owner); return result(ok, name + ": Nearby hostile mob se defend kar raha hoon."); }
            case UNSUPPORTED -> { return new Result(false, name + ": " + intent.unsupportedLabel() + " ka real action executor abhi add nahi hua; main jhootha success nahi bolunga."); }
            case CHAT -> { return new Result(false, ""); }
        }
        return new Result(false, name + ": Action start nahi ho paya.");
    }

    private Result result(boolean ok, String message) {
        return new Result(ok, ok ? message : "NPC action start nahi ho paya. Target ya NPC check karo.");
    }
}
