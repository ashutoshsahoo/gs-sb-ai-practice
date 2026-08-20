package in.ashu.practice.stock;

import in.ashu.practice.dto.Stock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockTool {

    private final StockService stockService;

    @Tool(description = "Get the latest price for a given stock name")
    public double priceByStockName(Stock stock) {
        log.debug("Getting the latest price for stock name={}", stock.name());
        return stockService.getStockPrice(stock);
    }
}
