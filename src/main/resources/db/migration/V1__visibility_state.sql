-- One row per player who is not showing everybody. The default state is stored as no row,
-- so a lobby with ten thousand visitors and forty hiders keeps a table of forty.
CREATE TABLE IF NOT EXISTS {prefix}state (
    player_id VARCHAR(36) NOT NULL,
    state     VARCHAR(16) NOT NULL,
    PRIMARY KEY (player_id)
);
