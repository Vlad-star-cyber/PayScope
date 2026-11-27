package com.example.pay_scope.Repositories.BankOperationJournal;

import com.example.pay_scope.entities.BankOperationJournalEntry;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BankOperationJournalRepository
        extends MongoRepository<BankOperationJournalEntry, ObjectId>, BankOperationJournalRepositoryCustom {
}
