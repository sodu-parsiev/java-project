package com.pakskiy.smpp.repository;

import com.pakskiy.smpp.dto.MessageIdCorrelationRecord;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CorrelationRepository extends CrudRepository<MessageIdCorrelationRecord, String> {}
