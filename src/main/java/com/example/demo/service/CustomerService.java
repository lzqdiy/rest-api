package com.example.demo.service;

import com.example.demo.Contract;
import com.example.demo.Customer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * 顧客情報の登録・照会・更新・削除と契約内容の照会を行うサービス。
 */
@Service
public class CustomerService {
    private static final String LIST_CUSTOMERS = loadSql("list-customers.sql");
    private static final String CREATE_CUSTOMER = loadSql("create-customer.sql");
    private static final String DELETE_CUSTOMER = loadSql("delete-customer.sql");
    private static final String GET_CUSTOMER = loadSql("get-customer.sql");
    private static final String UPDATE_CUSTOMER = loadSql("update-customer.sql");
    private static final String GET_CONTRACT = loadSql("get-contract.sql");

    private final JdbcClient jdbc;

    /** クラスの初期化時に、各 SQL ファイルをクラスパスから一度だけ読み込む。 */
    private static String loadSql(String fileName) {
        ClassPathResource resource = new ClassPathResource("sql/" + fileName);
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("SQL ファイルを読み込めません: " + resource.getPath(), ex);
        }
    }

    /**
     * 顧客・契約データの操作に使用する JDBC クライアントを受け取る。
     *
     * @param jdbc Spring が提供する JDBC クライアント
     */
    public CustomerService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 全顧客を顧客IDの昇順で取得する。
     *
     * @return 顧客一覧。登録がない場合は空のリスト
     */
    public List<Customer> listCustomers() {
        return jdbc.sql(LIST_CUSTOMERS)
                .query(Customer.class).list();
    }

    /**
     * 氏名と住所の前後の空白を取り除いて顧客を登録する。
     * 同じ顧客IDが既に存在する場合、既存の顧客情報は変更しない。
     *
     * @param customerId 新規顧客のID
     * @param name 氏名
     * @param address 住所
     * @return 登録した顧客情報。顧客IDが重複する場合は {@link Optional#empty()}
     */
    public Optional<Customer> createCustomer(String customerId, String name, String address) {
        return jdbc.sql(CREATE_CUSTOMER)
                .params(customerId, name.strip(), address.strip()).query(Customer.class).optional();
    }

    /**
     * 指定した顧客を削除する。関連する契約がある場合は外部キー制約により削除できない。
     *
     * @param customerId 削除対象の顧客ID
     * @return 削除した場合は {@code true}、顧客が存在しない場合は {@code false}
     * @throws org.springframework.dao.DataIntegrityViolationException 契約が対象の顧客を参照している場合
     */
    public boolean deleteCustomer(String customerId) {
        return jdbc.sql(DELETE_CUSTOMER).param(customerId).update() == 1;
    }

    /**
     * 顧客IDで顧客情報を照会する。
     *
     * @param customerId 照会対象の顧客ID
     * @return 顧客情報。該当する顧客がない場合は {@link Optional#empty()}
     */
    public Optional<Customer> getCustomer(String customerId) {
        return jdbc.sql(GET_CUSTOMER)
                .param(customerId).query(Customer.class).optional();
    }

    /**
     * 氏名と住所のうち、指定された項目だけを前後の空白を取り除いて更新する。
     * SQL の {@code COALESCE} により、{@code null} の項目は現在の値を保持する。
     *
     * @param customerId 更新対象の顧客ID
     * @param name 新しい氏名。変更しない場合は {@code null}
     * @param address 新しい住所。変更しない場合は {@code null}
     * @return 更新後の顧客情報。該当する顧客がない場合は {@link Optional#empty()}
     */
    public Optional<Customer> updateCustomer(String customerId, String name, String address) {
        return jdbc.sql(UPDATE_CUSTOMER)
                .params(name == null ? null : name.strip(), address == null ? null : address.strip(), customerId)
                .query(Customer.class).optional();
    }

    /**
     * 契約IDで契約内容を照会する。
     *
     * @param contractId 照会対象の契約ID
     * @return 契約情報。該当する契約がない場合は {@link Optional#empty()}
     */
    public Optional<Contract> getContract(String contractId) {
        return jdbc.sql(GET_CONTRACT)
                .param(contractId).query(Contract.class).optional();
    }
}
