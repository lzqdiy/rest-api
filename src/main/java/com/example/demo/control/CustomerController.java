package com.example.demo.control;

import com.example.demo.Contract;
import com.example.demo.Customer;
import com.example.demo.service.CustomerService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * 顧客情報の管理と契約内容の照会を受け付ける REST コントローラー。
 * リクエストの検証に失敗した場合は HTTP 400 を返す。
 */
@RestController
@RequestMapping(value = "/api", produces = "application/json;charset=UTF-8")
public class CustomerController {

    /**
     * 顧客登録リクエスト。
     *
     * @param customerId 半角英数字、ハイフン、アンダースコアで構成する顧客ID
     * @param name 氏名（必須）
     * @param address 住所（必須、200文字以内）
     */
    record CreateCustomer(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]+") String customerId,
                          @NotBlank String name, @NotBlank @Size(max = 200) String address) {}

    /**
     * 顧客情報の全項目更新リクエスト。
     *
     * @param name 更新後の氏名（必須）
     * @param address 更新後の住所（必須、200文字以内）
     */
    record ReplaceCustomer(@NotBlank String name, @NotBlank @Size(max = 200) String address) {}

    /**
     * 顧客情報の部分更新リクエスト。省略または {@code null} の項目は変更しない。
     *
     * @param name 新しい氏名
     * @param address 新しい住所（200文字以内）
     */
    record UpdateCustomer(String name, @Size(max = 200) String address) {}

    /**
     * 住所変更リクエスト。
     *
     * @param address 新しい住所（必須、200文字以内）
     */
    record AddressChange(@NotBlank @Size(max = 200) String address) {}

    private final CustomerService service;

    /**
     * 顧客・契約の処理を担当するサービスを受け取る。
     *
     * @param service 顧客サービス
     */
    public CustomerController(CustomerService service) {
        this.service = service;
    }

    /**
     * HEAD で顧客の存在を確認する。
     *
     * @param customerId 確認対象の顧客ID
     * @return 顧客が存在すれば HTTP 200、存在しなければ HTTP 404。いずれも本文なし
     */
    @RequestMapping(value = "/customers/{customerId}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> headCustomer(@PathVariable String customerId) {
        return service.getCustomer(customerId).isPresent()
                ? ResponseEntity.ok().contentType(org.springframework.http.MediaType
                        .parseMediaType("application/json;charset=UTF-8")).build()
                : ResponseEntity.notFound().build();
    }

    /**
     * 顧客一覧を取得する。
     *
     * @return 顧客IDの昇順に並べた顧客一覧。未登録の場合は空のリスト
     */
    @GetMapping("/customers")
    public List<Customer> listCustomers() {
        return service.listCustomers();
    }

    /**
     * 顧客を登録し、照会用の URI を {@code Location} ヘッダーに設定する。
     *
     * @param request 新規顧客のID、氏名、住所
     * @return 登録した顧客情報を含む HTTP 201 レスポンス
     * @throws ResponseStatusException 顧客IDが重複する場合（HTTP 409）
     */
    @PostMapping("/customers")
    public ResponseEntity<Customer> createCustomer(@Valid @RequestBody CreateCustomer request) {
        Customer customer = service.createCustomer(request.customerId(), request.name(), request.address())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT));
        return ResponseEntity.created(URI.create("/api/customers/" + customer.customerId())).body(customer);
    }

    /**
     * 顧客IDを維持したまま、氏名と住所の両方を更新する。
     *
     * @param customerId 更新対象の顧客ID
     * @param request 更新後の氏名と住所
     * @return 更新後の顧客情報
     * @throws ResponseStatusException 顧客が存在しない場合（HTTP 404）
     */
    @PutMapping("/customers/{customerId}")
    public Customer replaceCustomer(@PathVariable String customerId,
                                    @Valid @RequestBody ReplaceCustomer request) {
        return service.updateCustomer(customerId, request.name(), request.address())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * 氏名と住所のうち、指定された項目だけを更新する。
     *
     * @param customerId 更新対象の顧客ID
     * @param request 新しい氏名または住所（両方の指定も可）
     * @return 更新後の顧客情報
     * @throws ResponseStatusException 更新項目がないか、空文字または空白だけの値がある場合（HTTP 400）、
     *         または顧客が存在しない場合（HTTP 404）
     */
    @PatchMapping("/customers/{customerId}")
    public Customer updateCustomer(@PathVariable String customerId,
                                   @Valid @RequestBody UpdateCustomer request) {
        if ((request.name() == null && request.address() == null)
                || (request.name() != null && request.name().isBlank())
                || (request.address() != null && request.address().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return service.updateCustomer(customerId, request.name(), request.address())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * 顧客を削除し、成功時は本文なしの HTTP 204 を返す。
     *
     * @param customerId 削除対象の顧客ID
     * @throws ResponseStatusException 顧客が存在しない場合（HTTP 404）、または関連する契約などの
     *         整合性制約により削除できない場合（HTTP 409）
     */
    @DeleteMapping("/customers/{customerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(@PathVariable String customerId) {
        try {
            if (!service.deleteCustomer(customerId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer has linked records", ex);
        }
    }

    /**
     * 顧客IDで顧客情報を照会する。
     *
     * @param customerId 照会対象の顧客ID
     * @return 指定した顧客の登録情報
     * @throws ResponseStatusException 顧客が存在しない場合（HTTP 404）
     */
    @GetMapping("/customers/{customerId}")
    public Customer getCustomer(@PathVariable String customerId) {
        return service.getCustomer(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * 氏名を変更せずに住所だけを更新する。
     *
     * @param customerId 住所変更の対象となる顧客ID
     * @param request 新しい住所を含むリクエスト
     * @return 住所変更後の顧客情報
     * @throws ResponseStatusException 顧客が存在しない場合（HTTP 404）
     */
    @PostMapping("/customers/{customerId}/address")
    public Customer changeAddress(@PathVariable String customerId,
                                  @Valid @RequestBody AddressChange request) {
        return service.updateCustomer(customerId, null, request.address())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * 契約IDで契約内容を照会する。
     *
     * @param contractId 照会対象の契約ID
     * @return 指定した契約の情報
     * @throws ResponseStatusException 契約が存在しない場合（HTTP 404）
     */
    @GetMapping("/contracts/{contractId}")
    public Contract getContract(@PathVariable String contractId) {
        return service.getContract(contractId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
