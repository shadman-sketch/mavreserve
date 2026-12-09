package edu.uta.mavreserve.service;

import edu.uta.mavreserve.db.Database;
import edu.uta.mavreserve.model.Notification;
import edu.uta.mavreserve.model.User;

import java.time.LocalDateTime;
import java.util.List;

/** FR14: in-app notifications. An email channel would plug in here later. */
public class NotificationService {

    public void notify(int userId, String type, String message) {
        Database.add("INSERT INTO notifications (user_id, type, message, sent_at) VALUES (?,?,?,?)",
            userId, type, message, Database.ts(LocalDateTime.now().withNano(0)));
    }

    public void notifyRole(User.Role role, String type, String message) {
        for (User u : AuthService.usersWithRole(role)) {
            notify(u.getId(), type, message);
        }
    }

    public List<Notification> recent(int userId, int limit) {
        return Database.query(
            "SELECT * FROM notifications WHERE user_id = ? ORDER BY notification_id DESC FETCH FIRST "
                + Math.max(1, limit) + " ROWS ONLY",
            rs -> new Notification(rs.getInt("notification_id"), rs.getInt("user_id"), rs.getString("type"),
                rs.getString("channel"), rs.getString("message"), Database.ldt(rs.getTimestamp("sent_at"))),
            userId);
    }
}
