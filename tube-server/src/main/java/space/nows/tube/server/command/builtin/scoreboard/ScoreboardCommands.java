package space.nows.tube.server.command.builtin.scoreboard;

import space.nows.tube.api.scoreboard.Scoreboards;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;

import java.util.List;

public final class ScoreboardCommands {

    private ScoreboardCommands() {
    }

    public static List<ServerCommand> create(Scoreboards scoreboards, Targets targets) {
        return List.of(new TeamCommand(scoreboards, targets));
    }
}
