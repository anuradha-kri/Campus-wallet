package com.campuswallet;

import com.campuswallet.db.DatabaseManager;
import com.campuswallet.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.sql.SQLException;

/**
 * Application entry point for Campus Wallet.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            configureLookAndFeel();

            DatabaseManager databaseManager = new DatabaseManager();
            try {
                databaseManager.initializeSchema();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to initialize local SQLite database (" + DatabaseManager.DEFAULT_DB_FILE + "):\n" + ex.getMessage(),
                        "Database Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            MainFrame frame = new MainFrame(databaseManager);
            frame.setVisible(true);
        });
    }

    private static void configureLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing Look and Feel if Nimbus/system LAF cannot be loaded.
        }
    }
}
