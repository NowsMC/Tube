package space.nows.tube.server.command.builtin.world.block;

import space.nows.tube.api.command.CommandFailure;
import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.command.argument.Positions;
import space.nows.tube.api.command.argument.Suggestions;
import space.nows.tube.api.command.argument.Typing;
import space.nows.tube.api.world.Block;
import space.nows.tube.api.world.Location;
import space.nows.tube.api.world.World;
import space.nows.tube.server.command.builtin.Permissions;
import space.nows.tube.server.command.support.BlockBox;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;

import java.util.List;

final class CloneCommand extends ServerCommand {

    private final Targets targets;

    CloneCommand(Targets targets) {
        super("clone", Permissions.command("clone"), "clone <x1> <y1> <z1> <x2> <y2> <z2> <x> <y> <z> [replace|masked]");
        this.targets = targets;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        Location origin = targets.origin(sender);
        BlockBox source = BlockBox.between(Positions.readBlock(input, origin), Positions.readBlock(input, origin));
        Positions.BlockPosition destination = Positions.readBlock(input, origin);
        String mode = input.hasNext() ? input.keyword() : "replace";
        input.end();
        if (!mode.equals("replace") && !mode.equals("masked")) {
            throw input.usage();
        }
        source.checkEditable();
        Block[] copied = copy(origin.world(), source);
        int changed = paste(origin.world(), source, destination, copied, mode.equals("masked"));
        if (changed == 0) {
            throw new CommandFailure("No blocks were cloned");
        }
        sender.sendMessage("Successfully cloned " + changed + " block(s)");
    }

    private static Block[] copy(World world, BlockBox box) {
        Block[] blocks = new Block[(int) box.volume()];
        int index = 0;
        for (long x = box.minX(); x <= box.maxX(); x++) {
            for (long y = box.minY(); y <= box.maxY(); y++) {
                for (long z = box.minZ(); z <= box.maxZ(); z++) {
                    blocks[index++] = world.block((int) x, (int) y, (int) z);
                }
            }
        }
        return blocks;
    }

    private static int paste(World world, BlockBox box, Positions.BlockPosition to, Block[] blocks, boolean masked) {
        int changed = 0;
        int index = 0;
        for (long x = box.minX(); x <= box.maxX(); x++) {
            for (long y = box.minY(); y <= box.maxY(); y++) {
                for (long z = box.minZ(); z <= box.maxZ(); z++) {
                    Block block = blocks[index++];
                    if (masked && block.isAir()) {
                        continue;
                    }
                    world.setBlock((int) (to.x() + x - box.minX()), (int) (to.y() + y - box.minY()), (int) (to.z() + z - box.minZ()), block);
                    changed++;
                }
            }
        }
        return changed;
    }

    @Override
    public List<String> suggest(CommandSender sender, List<String> args) {
        if (Typing.position(args) == 9) {
            return Suggestions.matching(Typing.current(args), "masked", "replace");
        }
        return Positions.suggest(args, Typing.position(args) < 3 ? 0 : Typing.position(args) < 6 ? 3 : 6);
    }
}
