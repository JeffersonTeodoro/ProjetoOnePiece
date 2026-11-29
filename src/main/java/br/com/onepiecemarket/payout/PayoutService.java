package br.com.onepiecemarket.payout;

import br.com.onepiecemarket.payout.PayoutDtos.PayoutResponse;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import br.com.onepiecemarket.store.StoreMemberRole;

@Service
public class PayoutService {

    private final PayoutRepository payoutRepository;
    private final StoreMembershipRepository membershipRepository;

    public PayoutService(PayoutRepository payoutRepository, StoreMembershipRepository membershipRepository) {
        this.payoutRepository = payoutRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public Page<PayoutResponse> myPayouts(UUID userId, Pageable pageable) {
        List<UUID> storeIds = membershipRepository.findAllStoresForUser(userId).stream()
                .filter(membership -> membership.getRole() == StoreMemberRole.OWNER
                        || membership.getRole() == StoreMemberRole.ADMIN)
                .map(membership -> membership.getStore().getId())
                .toList();
        if (storeIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return payoutRepository.findByStoreIds(storeIds, pageable).map(payout -> new PayoutResponse(
                payout.getId(), payout.getSellerOrderId(), payout.getStatus(),
                payout.getAmount(), payout.getCurrency(), payout.getCreatedAt()));
    }
}
