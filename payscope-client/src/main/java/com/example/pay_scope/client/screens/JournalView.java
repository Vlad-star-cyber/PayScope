package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.App;
import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.*;
import com.example.pay_scope.client.ui.*;
import com.example.pay_scope.client.ui.DataTable.Col;
import com.example.pay_scope.client.ui.Ui.Choice;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Экран «Журнал ошибок платежей»: операции выписки банка, не принятые в учёт (UC-11). */
public final class JournalView extends View {
    private static final int SIZE = 10;

    private final DatePicker from = Ui.datePicker("С", null);
    private final DatePicker to = Ui.datePicker("По", null);
    private final ComboBox<Choice<ClientDto>> client = Ui.choices("Клиент: все", List.of(), ClientDto::name);
    private final ComboBox<Choice<Ref>> reason = Ui.choices("Причина: все", Refs.reasons(), Ref::name);
    private final VBox host = new VBox();
    private int page;

    @Override public String title() { return "Журнал ошибок платежей"; }
    @Override public String navKey() { return "journal"; }

    @Override
    public Node build() {
        HBox bar = Ui.filterBar(from, to, client, reason, Ui.spacer(), Ui.primary("Применить", () -> { page = 0; reload(); }));
        Async.run(Api::allClients, list -> Ui.addChoices(client, list, ClientDto::name), t -> { });
        reload();
        return new VBox(14, bar, host);
    }

    private void reload() {
        LocalDate f = from.getValue();
        LocalDate t = to.getValue();
        Instant fi = f == null ? null : f.atStartOfDay(Fmt.ZONE).toInstant();
        Instant ti = t == null ? null : t.plusDays(1).atStartOfDay(Fmt.ZONE).toInstant();
        String clientId = Ui.value(client) == null ? null : Ui.value(client).id();
        String rs = Ui.value(reason) == null ? null : Ui.value(reason).code();
        load(host, () -> Api.journal(fi, ti, clientId, rs, page, SIZE), pg -> {
            DataTable table = new DataTable(Col.left("Дата и время", 1.3), Col.left("Пользователь", 1), Col.left("Клиент", 1.8),
                    Col.left("Счёт", 0.9), Col.left("Номер операции", 1.2), Col.right("Сумма, BYN", 1.1), Col.left("Причина ошибки", 3));
            for (JournalDto e : pg.content()) {
                Label text = Ui.muted(e.reasonText() == null ? "" : e.reasonText());
                text.setWrapText(true);
                VBox reasonCell = new VBox(2, DataTable.bold(e.reasonName()), text);
                table.addRow(new Object[]{Fmt.dateTime(e.createdAt()), e.userLogin(), e.clientName() == null ? "—" : e.clientName(),
                        e.invoiceId() == null ? "—" : Fmt.invoiceNo(e.invoiceId()), e.bankOperationNumber(),
                        Fmt.money(e.amount()), reasonCell},
                        e.invoiceId() == null ? null : () -> App.shell().navigate(new InvoiceCardView(e.invoiceId())));
            }
            if (pg.content().isEmpty()) table.showEmpty("Записей не найдено");
            Pager pager = new Pager(n -> { page = n; reload(); });
            pager.update(pg.totalElements(), pg.number(), pg.size(), pg.content().size());
            VBox card = new VBox(table, pager);
            card.getStyleClass().add("table-card");
            return card;
        });
    }
}
