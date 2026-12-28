package dev.felnull.itts.core.savedata.repository.impl;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.felnull.itts.core.savedata.dao.DAO;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;

/**
 * キー取得用データ
 *
 * @param <T> キーの型
 */
final class KeyData<T> extends SaveDataBase {

    /**
     * キーのテーブル取得用プロバイダ
     */
    private final Function<DAO, DAO.KeyTable<T>> keyTableProvider;

    /**
     * IDのキャッシュ
     */
    private final Cache<T, Integer> idCache;

    /**
     * キーのキャッシュ
     */
    private final Cache<Integer, T> keyCache;

    KeyData(DataRepositoryImpl repository, Function<DAO, DAO.KeyTable<T>> keyTableProvider, int cacheSize) {
        super(repository);
        this.keyTableProvider = keyTableProvider;

        this.idCache = CacheBuilder.newBuilder().maximumSize(cacheSize).build();
        this.keyCache = CacheBuilder.newBuilder().maximumSize(cacheSize).build();
    }

    int getId(Connection connection, @NotNull T key) {
        try {
            return idCache.get(key, () -> getIdFromDB(connection, key));
        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to resolve key ID", e.getCause());
        }
    }

    OptionalInt getIdNullable(Connection connection, @Nullable T key) {
        return key == null ? OptionalInt.empty() : OptionalInt.of(getId(connection, key));
    }

    @Nullable
    T getKey(Connection connection, int keyId) {
        if (keyId == 0) {
            return null;
        }
        try {
            return keyCache.get(keyId, () -> getKeyFromDB(connection, keyId));
        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to resolve key", e.getCause());
        }
    }

    private int getIdFromDB(Connection connection, T key) throws SQLException {
        DAO.KeyTable<T> keyTable = keyTableProvider.apply(dao());
        OptionalInt keyId = keyTable.selectId(connection, key);

        if (keyId.isPresent()) {
            // キーが既に存在すれば返す
            return keyId.getAsInt();
        } else {
            // キーが存在しない場合は追加して返す
            keyTable.insertKeyIfNotExists(connection, key);
            return keyTable.selectId(connection, key).orElseThrow();
        }
    }

    private T getKeyFromDB(Connection connection, int keyId) throws SQLException {
        DAO.KeyTable<T> keyTable = keyTableProvider.apply(dao());
        Optional<T> key = keyTable.selectKey(connection, keyId);
        return key.orElse(null);
    }

}
