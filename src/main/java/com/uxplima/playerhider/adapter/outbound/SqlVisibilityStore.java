package com.uxplima.playerhider.adapter.outbound;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.playerhider.application.port.VisibilityStore;
import com.uxplima.playerhider.domain.VisibilityState;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StatementBinder;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlVisibilityStore implements VisibilityStore, Listener {

    private final String table;
    private final String selectSql;
    private final String deleteSql;
    private static final List<String> COLUMNS = List.of("player_id", "state");

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final Map<UUID, VisibilityState> loaded = new ConcurrentHashMap<>();

    private final Set<UUID> here = ConcurrentHashMap.newKeySet();

    private final DataSynchronizer sync;
    private volatile Consumer<UUID> changedElsewhere = player -> {};

    static final String CHANNEL = "uxmplayerhider:state";

    public SqlVisibilityStore(
            Database database, String table, Scheduler scheduler, Logger logger, DataSynchronizer sync) {
        this.table = Objects.requireNonNull(table, "table");
        this.selectSql = "SELECT state FROM " + table + " WHERE player_id = ?";
        this.deleteSql = "DELETE FROM " + table + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.sync = Objects.requireNonNull(sync, "sync");
        sync.subscribe(CHANNEL, this::heard);
    }

    @Override
    public Optional<VisibilityState> find(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return Optional.ofNullable(loaded.get(viewer));
    }

    @Override
    public void save(UUID viewer, VisibilityState state) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(state, "state");

        if (state == VisibilityState.ALL) {
            delete(viewer);
            return;
        }
        loaded.put(viewer, state);
        scheduler.async(() -> {
            write(viewer, state);
            tell(viewer);
        });
    }

    @Override
    public void delete(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        loaded.remove(viewer);
        scheduler.async(() -> {
            try {
                database.inTransaction(
                        sql -> sql.update(deleteSql, statement -> statement.setString(1, viewer.toString())));
            } catch (RuntimeException writeFailed) {
                logger.warn("Cannot delete the visibility state of {}", viewer, writeFailed);
            }
            tell(viewer);
        });
    }

    public void warm(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        here.add(viewer);
        try {
            read(viewer).ifPresent(state -> loaded.put(viewer, state));
        } catch (RuntimeException readFailed) {
            logger.warn("Cannot read the visibility state of {}; they start showing everybody", viewer, readFailed);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        warm(event.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID viewer = event.getPlayer().getUniqueId();
        here.remove(viewer);
        loaded.remove(viewer);
    }

    public void whenChangedElsewhere(Consumer<UUID> changed) {
        this.changedElsewhere = Objects.requireNonNull(changed, "changed");
    }

    private void tell(UUID viewer) {
        try {
            sync.publish(CHANNEL, viewer.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the visibility state of {} changed", viewer, notTold);
        }
    }

    private void heard(String message) {
        UUID viewer = UUID.fromString(message);
        if (!here.contains(viewer)) {
            return;
        }
        Optional<VisibilityState> fresh = read(viewer);
        loaded.compute(viewer, (ignored, held) -> here.contains(viewer) ? fresh.orElse(null) : null);
        changedElsewhere.accept(viewer);
    }

    private Optional<VisibilityState> read(UUID viewer) {
        return database.transaction(sql -> sql.queryFirst(
                        selectSql, statement -> statement.setString(1, viewer.toString()), this::toState))
                .flatMap(state -> state);
    }

    private void write(UUID viewer, VisibilityState state) {
        String upsert = database.dialect().upsert(table, "player_id", COLUMNS);
        StatementBinder binder = statement -> {
            statement.setString(1, viewer.toString());
            statement.setString(2, state.id());
        };
        try {
            database.inTransaction(sql -> sql.update(upsert, binder));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store the visibility state of {}", viewer, writeFailed);
        }
    }

    private Optional<VisibilityState> toState(ResultSet row) throws SQLException {
        String stored = row.getString("state");
        Optional<VisibilityState> state = VisibilityState.byId(stored);
        if (state.isEmpty()) {
            logger.warn("Unreadable visibility state in the database: {}", stored);
        }
        return state;
    }
}
