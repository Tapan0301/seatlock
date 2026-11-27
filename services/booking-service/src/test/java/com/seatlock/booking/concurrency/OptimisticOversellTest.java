package com.seatlock.booking.concurrency;

import com.seatlock.booking.TestcontainersConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "seatlock.allocation.strategy=optimistic")
@Import(TestcontainersConfiguration.class)
class OptimisticOversellTest extends AbstractOversellTest {
}