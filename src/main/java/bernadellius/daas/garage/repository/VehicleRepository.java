package bernadellius.daas.garage.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import bernadellius.daas.foundation.data.DataProviderException;
import bernadellius.daas.foundation.data.Range;
import bernadellius.daas.foundation.sql.AbstractRepository;
import bernadellius.daas.foundation.sql.ConnectionPool;
import bernadellius.daas.garage.domain.Vehicle;
import bernadellius.daas.garage.domain.VehicleStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Vehicle repository implementation.
 *
 * @since 0.1.0
 */
// FIXME: This class belongs to the garage-udal package and should be moved there. It is here temporarily until that package is coded.
@ApplicationScoped
public final class VehicleRepository extends AbstractRepository<Vehicle, String>
{

    @Inject
    ConnectionPool connPool;

    public VehicleRepository()
    {
        super();
    }

    @Override
    public Optional<Vehicle> fetch(String id)
    {
        checkActive();

        Vehicle result = null;

        var sql = """
                SELECT
                    *
                FROM
                    DAAS_GARAGE_VEHICLE
                WHERE
                     ID = ?
                """;

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            ps.setString(1, id);

            rs = ps.executeQuery();

            if (rs.next())
            {
                result = makeEntity(rs);
            }

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (!conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, rs);
        }

        return Optional.ofNullable(result);
    }

    @Override
    public Vehicle create(Vehicle domain)
    {
        checkActive();

        var sql = """
                               MERGE INTO DAAS_GARAGE_VEHICLE DGV
                USING (
                  VALUES (
                    ?, ?, ?,
                    (?::timestamp),
                    ?, ?, ?,
                    (?::timestamp),
                    ?, ?, ?
                  )
                ) AS INCOMING (
                  ID, STATUS, TYPE,
                  CREATED_AT, CREATED_BY_APPLICATION_ID, CREATED_BY_USER_ID, CREATED_WITH_TOKEN_ID,
                  LAST_MODIFIED_AT, LAST_MODIFIED_BY_APPLICATION_ID, LAST_MODIFIED_BY_USER_ID, LAST_MODIFIED_WITH_TOKEN_ID
                )
                               ON DGV.ID = INCOMING.ID
                               WHEN MATCHED THEN
                               UPDATE SET
                                   ID = INCOMING.ID,
                                   STATUS = INCOMING.STATUS,
                                   TYPE = INCOMING.TYPE,
                                   CREATED_AT = INCOMING.CREATED_AT,
                                   CREATED_BY_APPLICATION_ID = INCOMING.CREATED_BY_APPLICATION_ID,
                                   CREATED_BY_USER_ID = INCOMING.CREATED_BY_USER_ID,
                                   CREATED_WITH_TOKEN_ID = INCOMING.CREATED_WITH_TOKEN_ID,
                                   LAST_MODIFIED_AT = INCOMING.LAST_MODIFIED_AT,
                                   LAST_MODIFIED_BY_APPLICATION_ID = INCOMING.LAST_MODIFIED_BY_APPLICATION_ID,
                                   LAST_MODIFIED_BY_USER_ID = INCOMING.LAST_MODIFIED_BY_USER_ID,
                                   LAST_MODIFIED_WITH_TOKEN_ID = INCOMING.LAST_MODIFIED_WITH_TOKEN_ID
                               WHEN NOT MATCHED THEN
                               INSERT (
                                   ID,
                                   STATUS,
                                   TYPE,
                                   CREATED_AT,
                                   CREATED_BY_APPLICATION_ID,
                                   CREATED_BY_USER_ID,
                                   CREATED_WITH_TOKEN_ID,
                                   LAST_MODIFIED_AT,
                                   LAST_MODIFIED_BY_APPLICATION_ID,
                                   LAST_MODIFIED_BY_USER_ID,
                                   LAST_MODIFIED_WITH_TOKEN_ID
                               )
                               VALUES (
                                   INCOMING.ID,
                                   INCOMING.STATUS,
                                   INCOMING.TYPE,
                                   INCOMING.CREATED_AT,
                                   INCOMING.CREATED_BY_APPLICATION_ID,
                                   INCOMING.CREATED_BY_USER_ID,
                                   INCOMING.CREATED_WITH_TOKEN_ID,
                                   INCOMING.LAST_MODIFIED_AT,
                                   INCOMING.LAST_MODIFIED_BY_APPLICATION_ID,
                                   INCOMING.LAST_MODIFIED_BY_USER_ID,
                                   INCOMING.LAST_MODIFIED_WITH_TOKEN_ID
                               );
                           """;

        Connection conn = null;
        PreparedStatement ps = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            ps.setString(1, domain.getId());
            ps.setString(2, parseStatus(domain.getStatus()));
            ps.setString(3, domain.getType());

            if (domain.getCreatedAt() != null)
            {
                ps.setTimestamp(4, timestampFrom(domain.getCreatedAt()));
            }
            else
            {
                ps.setNull(4, java.sql.Types.TIMESTAMP);
            }

            ps.setString(5, domain.getCreatedByApplicationId());
            ps.setString(6, domain.getCreatedByUserId());
            ps.setString(7, domain.getCreatedWithTokenId());

            if (domain.getLastModifiedAt() != null)
            {
                ps.setTimestamp(8, timestampFrom(domain.getLastModifiedAt()));
            }
            else
            {
                ps.setNull(9, java.sql.Types.TIMESTAMP);
            }

            ps.setString(10, domain.getLastModifiedByApplicationId());
            ps.setString(11, domain.getLastModifiedByUserId());
            ps.setString(12, domain.getLastModifiedWithTokenId());

            final int count = ps.executeUpdate();

            if (count > 0)
                conn.commit();
            else
                conn.rollback();
        }
        catch (SQLException e)
        {
            try
            {
                if (conn != null && !conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new DataProviderException(e);
        }
        finally
        {
            connPool.discard(conn, ps);
        }

        return domain;
    }

    @Override
    public List<Vehicle> find(Vehicle example, Range range)
    {
        checkActive();

        final List<Vehicle> result = new ArrayList<>(range.getLimit().intValue());

        var select = """
                SELECT
                    DGV.*
                FROM
                    DAAS_GARAGE_VEHICLE                           DGV
                    """;

        var orderByAndRange = """
                OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                    """;

        var where = parseWhere(example);

        if (where.contains("Test"))
        {

        }

        var sql = "%s    %s %s".formatted(select, where, orderByAndRange);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            ps.setFetchSize(fetchSize);
            ps.setLong(1, range.getOffset());
            ps.setLong(2, range.getLimit());

            rs = ps.executeQuery();

            while (rs.next())
            {
                var entity = makeEntity(rs);
                result.add(entity);
            }

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (!conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, rs);
        }

        return result;
    }

    @Override
    public List<Vehicle> list(Range range)
    {
        checkActive();

        final List<Vehicle> result = new ArrayList<>(range.getLimit().intValue());

        var select = """
                    SELECT
                        *
                    FROM
                        DAAS_GARAGE_VEHICLE
                """;

        var orderBy = """
                    ORDER BY
                        LAST_MODIFIED_AT ASC NULLS FIRST,
                        CREATED_AT ASC
                    OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """;

        var where = parseWhere(Vehicle.builder().build());

        var sql = "%s    %s%s".formatted(select, where, orderBy);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            ps.setFetchSize(fetchSize);
            ps.setLong(1, range.getOffset());
            ps.setLong(2, range.getLimit());

            rs = ps.executeQuery();

            while (rs.next())
            {
                var entity = makeEntity(rs);
                result.add(entity);
            }

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (!conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, rs);
        }

        return result;
    }

    @Override
    public long count()
    {
        checkActive();

        var result = 0L;

        var sql = """
                SELECT
                    COUNT(*)
                FROM
                    DAAS_GARAGE_VEHICLE
                """;

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            rs = ps.executeQuery();

            if (rs.next())
            {
                result = rs.getLong(1);
            }

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (!conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, rs);
        }

        return result;
    }

    @Override
    public long count(Vehicle example)
    {
        checkActive();

        var result = 0L;

        var select = """
                SELECT
                    COUNT(DISTINCT DGV.ID)
                FROM
                    DAAS_GARAGE_VEHICLE                    DGV
                    """;

        var where = parseWhere(example);

        var sql = "%s %s".formatted(select, where);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            rs = ps.executeQuery();

            if (rs.next())
            {
                result = rs.getLong(1);
            }

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (!conn.isClosed())
                    conn.rollback();
            }
            catch (SQLException e1)
            {
                e.setNextException(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, rs);
        }

        return result;
    }

    @Override
    public void delete(String id)
    {
        checkActive();

        var sql = """
                    DELETE
                    FROM
                        DAAS_GARAGE_VEHICLE
                    WHERE
                        ID = ?
                """;

        Connection conn = null;
        PreparedStatement ps = null;

        try
        {
            conn = connPool.acquire();
            ps = conn.prepareStatement(sql);

            ps.setString(1, id);

            int rowsAffected = ps.executeUpdate();

            if (nonNull(rowsAffected))
            {

            }

            System.out.println("DELETE rowsAffected = " + rowsAffected);

            conn.commit();
        }
        catch (final SQLException e)
        {
            try
            {
                if (conn != null && !conn.isClosed())
                {
                    conn.rollback();
                }
            }
            catch (SQLException e1)
            {
                e.addSuppressed(e1);
            }

            throw new IllegalStateException(e.getMessage(), e);
        }
        finally
        {
            connPool.discard(conn, ps, null);
        }
    }

    private String parseWhere(Vehicle example)
    {
        var where = "";

        if (example == null)
        {
            return where;
        }

        if (nonNull(example.getId()) && !isBlank(example.getId()))
        {
            where = "DGV.ID = '%s'".formatted(example.getId());
        }
        if (nonNull(example.getStatus()))
        {
            where = "%s DGV.STATUS = '%s'".formatted(addAnd(where), example.getStatus().toString().toLowerCase());
        }
        if (nonNull(example.getType()))
        {
            where = "%s DGV.TYPE = '%s'".formatted(addAnd(where), example.getType().toString().toLowerCase());
        }

        if (!isBlank(where))
        {
            where = "WHERE\n        %s\n".formatted(where);
        }

        return where;
    }

    private Vehicle makeEntity(ResultSet rs) throws SQLException
    {
        return Vehicle

                .builder()

                .withId(rs.getString("ID"))
                .withStatus(VehicleStatus.from(rs.getString("STATUS")))
                .withType(rs.getString("TYPE"))
                .withCreatedAt(zonedDateTimeFrom(rs.getTimestamp("CREATED_AT")))
                .withCreatedByApplicationId(rs.getString("CREATED_BY_APPLICATION_ID"))
                .withCreatedByUserId(rs.getString("CREATED_BY_USER_ID"))
                .withCreatedWithTokenId(rs.getString("CREATED_WITH_TOKEN_ID"))
                .withLastModifiedAt(zonedDateTimeFrom(rs.getTimestamp("LAST_MODIFIED_AT")))
                .withLastModifiedByApplicationId(rs.getString("LAST_MODIFIED_BY_APPLICATION_ID"))
                .withLastModifiedByUserId(rs.getString("LAST_MODIFIED_BY_USER_ID"))
                .withLastModifiedWithTokenId(rs.getString("LAST_MODIFIED_WITH_TOKEN_ID"))

                .build();
    }

    private String parseStatus(VehicleStatus status)
    {
        return nonNull(status) ? status.name().toLowerCase() : null;
    }
}