package com.document.mydrive.model;

import org.hibernate.HibernateException;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.IdentifierGenerator;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class FolderIdGenerator implements IdentifierGenerator {

    @Override
    public Serializable generate(SharedSessionContractImplementor session, Object object) throws HibernateException {
        String prefix = "FLR-";
        if (object instanceof Folder) {
            Folder folder = (Folder) object;
            if (folder.getUser() != null) {
                prefix += folder.getUser().getId() + "-";
            }
        }
        // Order by length first to handle FLR10 > FLR2 correctly
        String query = "SELECT id FROM folders WHERE id LIKE '" + prefix + "%' ORDER BY LENGTH(id) DESC, id DESC";

        try (Connection connection = session.getJdbcConnectionAccess().obtainConnection();
             Statement statement = connection.createStatement()) {

            statement.setMaxRows(1);

            try (ResultSet rs = statement.executeQuery(query)) {
                if (rs.next()) {
                    String maxId = rs.getString("id");
                    // Extract the numeric part (e.g., "1" from "FLR1")
                    String numericPart = maxId.substring(prefix.length());
                    try {
                        int id = Integer.parseInt(numericPart);
                        return prefix + (id + 1);
                    } catch (NumberFormatException e) {
                        // Fallback if parsing fails
                    }
                }
            }
        } catch (SQLException e) {
            throw new HibernateException("Unable to generate Folder ID", e);
        }

        return prefix + "1";
    }
}