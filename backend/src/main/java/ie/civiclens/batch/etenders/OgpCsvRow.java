package ie.civiclens.batch.etenders;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class OgpCsvRow {

    @CsvBindByName(column = "Tender ID")
    private String tenderId;

    @CsvBindByName(column = "Contracting Authority")
    private String contractingAuthority;

    @CsvBindByName(column = "Tender/Contract Name")
    private String contractName;

    @CsvBindByName(column = "Main Cpv Code")
    private String mainCpvCode;

    @CsvBindByName(column = "Award Published")
    private String awardPublished;

    @CsvBindByName(column = "Awarded Value (€)")
    private String awardedValue;

    @CsvBindByName(column = "Awarded Suppliers")
    private String awardedSuppliers;

    @CsvBindByName(column = "No of Bids Received")
    private String bidsReceived;

    @CsvBindByName(column = "Threshold Level")
    private String thresholdLevel;
}
