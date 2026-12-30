
package com.joysistvi.recordingapp.repository;

import com.joysistvi.recordingapp.config.DbConnection;
import com.joysistvi.recordingapp.model.Playlist;
import com.joysistvi.recordingapp.model.Song;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PlaylistRepositoryImpl implements PlaylistRepository {

    private final DbConnection dbConnection;

    public PlaylistRepositoryImpl(DbConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public List<Playlist> findAllActive() {
        List<Playlist> playlists = new ArrayList<>();

        String sql = "SELECT id, name, user_id, is_archived " +
                "FROM playlists WHERE is_archived = 0 ORDER BY id ASC";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                playlists.add(mapResultSet(resultSet));
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving active playlists: " + e.getMessage());
        }

        return playlists;
    }

    @Override
    public List<Playlist> findAllArchived() {
        List<Playlist> playlists = new ArrayList<>();

        String sql = "SELECT id, name, user_id, is_archived " +
                "FROM playlists WHERE is_archived = 1 ORDER BY id ASC";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                playlists.add(mapResultSet(resultSet));
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving archived playlists: " + e.getMessage());
        }

        return playlists;
    }

    @Override
    public boolean save(Playlist playlist) {
        String sql = "INSERT INTO playlists (name, user_id, is_archived) " +
                "VALUES (?, ?, ?)";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playlist.getName());
            statement.setInt(2, playlist.getUserId());
            statement.setBoolean(3, playlist.getArchived());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error saving playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean update(Playlist playlist) {
        String sql = "UPDATE playlists SET name = ?, user_id = ? WHERE id = ?";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playlist.getName());
            statement.setInt(2, playlist.getUserId());
            statement.setInt(3, playlist.getId());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error updating playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM playlists WHERE id = ?";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean archiveById(int id) {
        String sql = "UPDATE playlists SET is_archived = 1 WHERE id = ?";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error archiving playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean restoreById(int id) {
        String sql = "UPDATE playlists SET is_archived = 0 WHERE id = ?";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error restoring playlist: " + e.getMessage());
            return false;
        }
    }


    @Override
    public List<Playlist> searchByName(String keyword) {
        List<Playlist> playlists = new ArrayList<>();

        String sql = "SELECT id, name, user_id, is_archived " +
                "FROM playlists " +
                "WHERE name LIKE ? AND is_archived = 0 ORDER BY id ASC";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + keyword + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    playlists.add(mapResultSet(resultSet));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching playlists: " + e.getMessage());
        }

        return playlists;
    }

    @Override
    public List<Song> findSongByPlaylistId(int playlistId) {
        return findSongsByPlaylistId(playlistId);
    }

    @Override
    public List<Playlist> findByUserId(int userId) {
        List<Playlist> playlists = new ArrayList<>();

        String sql = "SELECT id, name, user_id, is_archived " +
                "FROM playlists " +
                "WHERE user_id = ? AND is_archived = 0 " +
                "ORDER BY id ASC";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    playlists.add(mapResultSet(resultSet));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving user playlists: " + e.getMessage());
        }

        return playlists;
    }

    @Override
    public boolean addSongToPlaylist(int playlistId, int songId) {

        String checkSql = "SELECT id, is_archived FROM playlist_songs " +
                "WHERE playlist_id = ? AND song_id = ?";

        String insertSql = "INSERT INTO playlist_songs " +
                "(playlist_id, song_id, is_archived) VALUES (?, ?, 0)";

        String restoreSql = "UPDATE playlist_songs " +
                "SET is_archived = 0 WHERE id = ?";

        try (Connection connection = dbConnection.connect()) {

            connection.setAutoCommit(false);

            try {
                Integer existingId = null;
                boolean archived = false;

                try (PreparedStatement checkStatement =
                             connection.prepareStatement(checkSql)) {

                    checkStatement.setInt(1, playlistId);
                    checkStatement.setInt(2, songId);

                    try (ResultSet resultSet = checkStatement.executeQuery()) {
                        if (resultSet.next()) {
                            existingId = resultSet.getInt("id");
                            archived = resultSet.getBoolean("is_archived");
                        }
                    }
                }

                if (existingId != null) {

                    if (!archived) {
                        connection.rollback();
                        return false;
                    }

                    try (PreparedStatement restoreStatement =
                                 connection.prepareStatement(restoreSql)) {

                        restoreStatement.setInt(1, existingId);

                        boolean restored =
                                restoreStatement.executeUpdate() > 0;

                        if (restored) {
                            connection.commit();
                        } else {
                            connection.rollback();
                        }

                        return restored;
                    }

                } else {

                    try (PreparedStatement insertStatement =
                                 connection.prepareStatement(insertSql)) {

                        insertStatement.setInt(1, playlistId);
                        insertStatement.setInt(2, songId);

                        boolean inserted =
                                insertStatement.executeUpdate() > 0;

                        if (inserted) {
                            connection.commit();
                        } else {
                            connection.rollback();
                        }

                        return inserted;
                    }
                }

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Error adding song to playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean removeSongsFromPlaylist(int playlistId, int songId) {

        String sql = "UPDATE playlist_songs " +
                "SET is_archived = 1 " +
                "WHERE playlist_id = ? AND song_id = ? AND is_archived = 0";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, playlistId);
            statement.setInt(2, songId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error removing song from playlist: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Song> findSongsByPlaylistId(int playlistId) {

        List<Song> songs = new ArrayList<>();

        String sql = "SELECT s.id, s.title, s.genre, s.length, " +
                "s.album_id, al.name AS album_name " +
                "FROM playlist_songs ps " +
                "JOIN songs s ON ps.song_id = s.id " +
                "JOIN albums al ON s.album_id = al.id " +
                "WHERE ps.playlist_id = ? " +
                "AND ps.is_archived = 0 " +
                "AND s.is_archived = 0 " +
                "ORDER BY s.id ASC";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, playlistId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    Song song = new Song(
                            resultSet.getInt("id"),
                            resultSet.getString("title"),
                            resultSet.getString("genre"),
                            resultSet.getString("length"),
                            resultSet.getInt("album_id"),
                            resultSet.getString("album_name")
                    );

                    songs.add(song);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving playlist songs: " + e.getMessage());
        }

        return songs;
    }

    @Override
    public Playlist findById(int id) {

        String sql = "SELECT id, name, user_id, is_archived " +
                "FROM playlists WHERE id = ?";

        try (Connection connection = dbConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error finding playlist: " + e.getMessage());
        }

        return null;
    }

    private Playlist mapResultSet(ResultSet resultSet) throws SQLException {
        return new Playlist(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getInt("user_id"),
                resultSet.getBoolean("is_archived")
        );
    }
}