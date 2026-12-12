package kr.moadream.funding.adapter.inbound.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.Policy;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Command;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;

public record OpenFundingRequest(
        @NotNull @Pattern(regexp = ID) String lookupId,
        @NotNull FundingType type,
        @Pattern(regexp = TEXT) String recipientName,
        List<@NotNull @Pattern(regexp = ID) String> wishItemIds,
        List<@NotNull @Valid Product> items,
        @Min(Policy.GOAL_MIN_AMOUNT) Long goalAmount,
        boolean goalConfirmed,
        @NotNull LocalDate endDate) {

    private static final String ID = "[A-Za-z0-9]{" + NanoId.LENGTH + "}";
    private static final String TEXT = "[^\\p{Cc}\\p{Cs}]*";
    private static final String PRODUCT_URL = "(?i)https?://[^/?#@:\\s\\p{Cc}\\p{Cs}\\\\]"
            + "[^/?#@\\s\\p{Cc}\\p{Cs}\\\\]*([/?#][^\\s\\p{Cc}\\p{Cs}\\\\]*)?";

    Command toCommand() {
        return new Command(lookupId, type, recipientName, wishItemIds,
                items == null ? null : items.stream().map(Product::toItem).toList(),
                goalAmount, goalConfirmed, endDate);
    }

    public record Product(
            @NotBlank @Size(max = 100) @Pattern(regexp = TEXT) String name,
            @NotNull @Min(1) Long price,
            @Size(max = 50) @Pattern(regexp = TEXT) String storeName,
            @Size(max = 2048) @Pattern(regexp = PRODUCT_URL) String url,
            @Size(max = 255) @Pattern(regexp = GetImageUrlQuery.KEY_REGEX) String imageKey) {

        Item toItem() {
            return new Item(name.strip(), price, storeName, url, imageKey);
        }
    }
}
