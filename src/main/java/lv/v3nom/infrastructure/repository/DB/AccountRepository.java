package lv.v3nom.infrastructure.repository.DB;

import lv.v3nom.domain.model.Account;
import lv.v3nom.domain.value.AccountId;
import lv.v3nom.domain.value.CustomerId;

import java.util.List;

public interface AccountRepository {
    void save(Account account);
    Account findById(AccountId accountId);
    List<Account> findAll();
    List<Account> findByCustomerId(CustomerId customerId);
}
