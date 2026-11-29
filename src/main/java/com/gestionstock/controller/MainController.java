package com.gestionstock.controller;

import com.gestionstock.config.Async;
import com.gestionstock.config.Database;
import com.gestionstock.dto.DashboardStats;
import com.gestionstock.model.*;
import com.gestionstock.service.StockService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.Node;
import javafx.util.Duration;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletionException;

public class MainController {
    private static final int PAGE_SIZE=50;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    @FXML private Label title,subtitle,status,productsValue,quantityValue,amountValue,alertsValue,alertSummary,notificationCount;
    @FXML private StackPane content;
    @FXML private VBox formView,formFields;
    @FXML private Label formHeading,formMessage;
    @FXML private Button saveFormButton;
    @FXML private TableView<Object> table;
    @FXML private TableView<Mouvement> recentTable;
    @FXML private TextField searchField;
    @FXML private HBox filters, searchBox, actionBar;
    @FXML private ComboBox<Produit> productFilter;
    @FXML private ChoiceBox<String> typeFilter;
    @FXML private DatePicker fromDate,toDate;
    @FXML private Button addButton,editButton,archiveButton,deleteButton,previousButton,nextButton;
    @FXML private Button dashboardNav,categoriesNav,productsNav,movementsNav,alertsNav,historyNav;
    private final StockService service=new StockService();
    private String page="dashboard";
    private int pageIndex;
    private List<Produit> latestProducts=List.of();
    private Timeline refreshTimer;
    private Runnable saveAction;

    @FXML private void initialize(){
        typeFilter.getItems().setAll("Tous les types","ENTREE","SORTIE");typeFilter.getSelectionModel().selectFirst();
        configureNavigationStyles();configureRecentTable();showDashboard();
        refreshTimer=new Timeline(new KeyFrame(Duration.seconds(60),e->loadDashboard()));refreshTimer.setCycleCount(Timeline.INDEFINITE);refreshTimer.play();
    }
    @FXML private void showDashboard(){page="dashboard";setActiveNavigation(dashboardNav);pageIndex=0;setPageHeading("Vue d’ensemble","Vue d’ensemble de votre stock et de l’activité");cancelInlineFormView();setTools(false,false,false,false,false,false);content.getChildren().get(0).setVisible(true);content.getChildren().get(1).setVisible(false);content.getChildren().get(1).setManaged(false);loadDashboard();}
    @FXML private void showCategories(){page="categories";setActiveNavigation(categoriesNav);pageIndex=0;setPageHeading("Catégories","Organisez vos produits par famille");cancelInlineFormView();setTools(false,false,true,true,false,true);showTable();loadCategories();}
    @FXML private void showProducts(){page="products";setActiveNavigation(productsNav);pageIndex=0;setPageHeading("Produits","Gérez votre catalogue et vos niveaux de stock");cancelInlineFormView();setTools(true,false,true,true,true,false);searchField.setPromptText("Rechercher un produit…");showTable();loadProducts();}
    @FXML private void showMovements(){page="movement";setActiveNavigation(movementsNav);pageIndex=0;setPageHeading("Mouvements de stock","Enregistrez les entrées et sorties en toute traçabilité");cancelInlineFormView();setTools(false,false,true,false,false,false);showTable();loadMovementProducts();}
    @FXML private void showAlerts(){page="alerts";setActiveNavigation(alertsNav);pageIndex=0;setPageHeading("Alertes de stock","Produits sous leur seuil de réapprovisionnement");cancelInlineFormView();setTools(false,false,false,false,false,false);showTable();service.alertes().whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else renderProducts(rows);}));}
    @FXML private void showHistory(){page="history";setActiveNavigation(historyNav);pageIndex=0;setPageHeading("Historique des mouvements","Retrouvez les opérations par produit, type et période");cancelInlineFormView();setTools(false,true,false,false,false,false);showTable();loadHistoryFilters();loadHistory();}
    private void setPageHeading(String heading,String description){title.setText(heading);subtitle.setText(description);}
    private void setActiveNavigation(Button selected){
        for(Button button:List.of(dashboardNav,categoriesNav,productsNav,movementsNav,alertsNav,historyNav)){
            button.getStyleClass().remove("active");
            styleNavigationButton(button,button.isHover()||button.isFocused()?"hover":"idle");
        }
        if(selected!=null){
            if(!selected.getStyleClass().contains("active"))selected.getStyleClass().add("active");
            styleNavigationButton(selected,"active");
        }
    }
    private void configureNavigationStyles(){for(Button button:List.of(dashboardNav,categoriesNav,productsNav,movementsNav,alertsNav,historyNav)){
        button.setOnMouseEntered(e->{if(!button.getStyleClass().contains("active"))styleNavigationButton(button,"hover");});
        button.setOnMouseExited(e->{if(!button.getStyleClass().contains("active"))styleNavigationButton(button,button.isFocused()?"hover":"idle");});
        button.focusedProperty().addListener((obs,wasFocused,isFocused)->{if(!button.getStyleClass().contains("active"))styleNavigationButton(button,isFocused?"hover":"idle");});
    }}
    private void styleNavigationButton(Button button,String state){
        String common="-fx-alignment: CENTER_LEFT; -fx-content-display: LEFT; -fx-graphic-text-gap: 13; -fx-pref-width: 195; -fx-min-width: 195; -fx-max-width: 2000; -fx-min-height: 46; -fx-text-fill: #d4ddeb; -fx-background-radius: 9; -fx-border-color: transparent; -fx-border-width: 0; -fx-padding: 12 13; -fx-font-weight: normal;";
        switch(state){
            case "active"->button.setStyle("-fx-background-color: #315fc5; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 9; -fx-border-color: transparent transparent transparent #a8c3ff; -fx-border-width: 0 0 0 3; -fx-padding: 12 13 12 10; -fx-alignment: CENTER_LEFT; -fx-content-display: LEFT; -fx-graphic-text-gap: 13; -fx-pref-width: 195; -fx-min-width: 195; -fx-max-width: 2000; -fx-min-height: 46;");
            case "hover"->button.setStyle("-fx-background-color: #2a3a55; "+common);
            default->button.setStyle("-fx-background-color: transparent; "+common);
        }
    }
    private void setTools(boolean search,boolean historyFilters,boolean add,boolean edit,boolean archive,boolean delete){
        searchBox.setVisible(search);searchBox.setManaged(search);filters.setVisible(historyFilters);filters.setManaged(historyFilters);
        addButton.setVisible(add);addButton.setManaged(add);editButton.setVisible(edit);editButton.setManaged(edit);archiveButton.setVisible(archive);archiveButton.setManaged(archive);deleteButton.setVisible(delete);deleteButton.setManaged(delete);
        boolean hasActions=add||edit||archive||delete;actionBar.setVisible(hasActions);actionBar.setManaged(hasActions);
        previousButton.setVisible(page.equals("products")||page.equals("history"));previousButton.setManaged(previousButton.isVisible());nextButton.setVisible(previousButton.isVisible());nextButton.setManaged(nextButton.isVisible());
    }
    private void showTable(){content.getChildren().get(0).setVisible(false);content.getChildren().get(1).setManaged(true);content.getChildren().get(1).setVisible(true);formView.setVisible(false);formView.setManaged(false);}
    @FXML private void addItem(){switch(page){case "categories"->categoryForm(null);case "products"->productForm(null);case "movement"->movementForm();default->{}}}
    @FXML private void editItem(){Object selected=table.getSelectionModel().getSelectedItem();if(selected==null){status.setText("Sélectionne une ligne à modifier.");return;}if(selected instanceof Categorie c)categoryForm(c);else if(selected instanceof Produit p)productForm(p);}
    @FXML private void deleteItem(){Object selected=table.getSelectionModel().getSelectedItem();if(!(selected instanceof Categorie c)){status.setText("Sélectionne une catégorie.");return;}VBox prompt=new VBox(14,new Label("Supprimer la catégorie « "+c.nom()+" » ?"),new Label("La suppression sera refusée si des produits lui sont associés."));showInlineForm("Confirmer la suppression",prompt,"Supprimer",()->submit(service.supprimerCategorie(c.id()),"Catégorie supprimée.",this::loadCategories));}
    @FXML private void archiveItem(){Object selected=table.getSelectionModel().getSelectedItem();if(!(selected instanceof Produit p)){status.setText("Sélectionne un produit à archiver.");return;}VBox prompt=new VBox(14,new Label("Archiver « "+p.nom()+" » ?"),new Label("Le produit ne sera plus actif, mais son historique sera conservé."));showInlineForm("Confirmer l’archivage",prompt,"Archiver",()->submit(service.archiver(p.id()),"Produit archivé.",()->{loadProducts();loadDashboard();}));}
    @FXML private void applySearch(){pageIndex=0;if(page.equals("products"))loadProducts();else if(page.equals("history")){pageIndex=0;loadHistory();}}
    @FXML private void applyFilters(){pageIndex=0;loadHistory();}
    @FXML private void clearFilters(){productFilter.getSelectionModel().clearSelection();typeFilter.getSelectionModel().selectFirst();fromDate.setValue(null);toDate.setValue(null);pageIndex=0;loadHistory();}
    @FXML private void previousPage(){if(pageIndex>0){pageIndex--;loadCurrentPage();}}
    @FXML private void nextPage(){pageIndex++;loadCurrentPage();}
    @FXML private void refresh(){if(page.equals("dashboard"))loadDashboard();else loadCurrentPage();}
    private void loadCurrentPage(){switch(page){case "products"->loadProducts();case "history"->loadHistory();case "categories"->loadCategories();case "alerts"->showAlerts();}}
    private void loadDashboard(){
        service.stats().whenComplete((stats,e)->Platform.runLater(()->{if(e!=null){showError(e);return;}renderStats(stats);}));
        service.mouvements(null,null,null,null,0,6).whenComplete((rows,e)->Platform.runLater(()->{if(e==null)recentTable.getItems().setAll(rows);else showError(e);}));
        service.alertes().whenComplete((rows,e)->Platform.runLater(()->{if(e==null){String summary=rows.stream().limit(5).map(p->p.nom()+" ("+p.stock()+" restant(s), seuil "+p.seuil()+")").reduce((a,b)->a+"  •  "+b).orElse("Aucun produit sous le seuil.");alertSummary.setText(summary);}else showError(e);}));
    }
    private void renderStats(DashboardStats s){productsValue.setText(String.valueOf(s.produits()));quantityValue.setText(String.valueOf(s.quantite()));amountValue.setText(s.valeur().toPlainString()+" Ar");alertsValue.setText(String.valueOf(s.alertes()));setNotificationCount(s.alertes());status.setText("Données actualisées");}
    private void setNotificationCount(long count){String badge=count>9?"9+":String.valueOf(count);notificationCount.setText(badge);notificationCount.setVisible(count>0);notificationCount.setManaged(count>0);}
    private void loadCategories(){service.categories().whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else{clearColumns();column("Catégorie",o->((Categorie)o).nom());column("Description",o->safe(((Categorie)o).description()));column("Produits associés",o->String.valueOf(((Categorie)o).nombreProduits()));table.getItems().setAll(rows);}}));}
    private void loadProducts(){service.produits(searchField.getText(),pageIndex,PAGE_SIZE).whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else renderProducts(rows);}));}
    private void renderProducts(List<Produit> rows){clearColumns();column("Produit",o->((Produit)o).nom());column("Catégorie",o->((Produit)o).categorie());column("Prix unitaire",o->((Produit)o).prix()+" Ar");column("Stock",o->String.valueOf(((Produit)o).stock()));column("Seuil",o->String.valueOf(((Produit)o).seuil()));column("État",o->((Produit)o).stock()<((Produit)o).seuil()?"À réapprovisionner":"Normal");table.getItems().setAll(rows);}
    private void loadMovementProducts(){service.produits("",0,1000).whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else{latestProducts=rows;renderSimple(rows.stream().map(p->p.nom()+" — stock "+p.stock()+" — "+p.categorie()).toList());}}));}
    private void loadHistoryFilters(){service.tousProduits().whenComplete((rows,e)->Platform.runLater(()->{if(e==null){productFilter.getItems().setAll(rows);productFilter.getSelectionModel().clearSelection();}}));}
    private void loadHistory(){Integer id=productFilter.getValue()==null?null:productFilter.getValue().id();String type=typeFilter.getValue()==null||typeFilter.getValue().startsWith("Tous")?null:typeFilter.getValue();LocalDate from=fromDate.getValue(),to=toDate.getValue();service.mouvements(id,type,from,to,pageIndex,PAGE_SIZE).whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else renderMouvements(rows);}));}
    private void renderMouvements(List<Mouvement> rows){clearColumns();column("Date",o->((Mouvement)o).date().format(DATE));column("Produit",o->((Mouvement)o).produit());column("Type",o->((Mouvement)o).type());column("Quantité",o->String.valueOf(((Mouvement)o).quantite()));column("Observation",o->safe(((Mouvement)o).observation()));table.getItems().setAll(rows);}
    private void configureRecentTable(){TableColumn<Mouvement,String> date=new TableColumn<>("Date"),name=new TableColumn<>("Produit"),type=new TableColumn<>("Type"),quantity=new TableColumn<>("Quantité");date.setCellValueFactory(d->new SimpleStringProperty(d.getValue().date().format(DATE)));name.setCellValueFactory(d->new SimpleStringProperty(d.getValue().produit()));type.setCellValueFactory(d->new SimpleStringProperty(d.getValue().type()));quantity.setCellValueFactory(d->new SimpleStringProperty(String.valueOf(d.getValue().quantite())));date.setPrefWidth(170);name.setPrefWidth(260);type.setPrefWidth(110);quantity.setPrefWidth(100);recentTable.getColumns().setAll(date,name,type,quantity);}
    private void clearColumns(){table.getItems().clear();table.getColumns().clear();}
    private void column(String name,java.util.function.Function<Object,String> value){TableColumn<Object,String> c=new TableColumn<>(name);c.setCellValueFactory(d->new SimpleStringProperty(value.apply(d.getValue())));c.setPrefWidth(155);table.getColumns().add(c);}
    private void renderSimple(List<String> rows){clearColumns();column("Produit actif — sélectionne une ligne puis clique sur + Ajouter pour enregistrer un mouvement",Object::toString);table.getItems().setAll(rows);}
    private void categoryForm(Categorie existing){TextField name=new TextField(existing==null?"":existing.nom());TextArea description=new TextArea(existing==null?"":safe(existing.description()));description.setPrefRowCount(3);GridPane form=formGrid();form.addRow(0,new Label("Nom"),name);form.addRow(1,new Label("Description"),description);showInlineForm(existing==null?"Nouvelle catégorie":"Modifier la catégorie",form,"Enregistrer",()->submit(service.enregistrerCategorie(existing==null?null:existing.id(),name.getText(),description.getText()),"Catégorie enregistrée.",this::loadCategories));}
    private void productForm(Produit existing){service.categories().whenComplete((categories,e)->Platform.runLater(()->{if(e!=null){showError(e);return;}if(categories.isEmpty()){status.setText("Crée d’abord une catégorie.");return;}showProductForm(existing,categories);}));}
    private void showProductForm(Produit existing,List<Categorie> categories){TextField name=new TextField(existing==null?"":existing.nom()),description=new TextField(existing==null?"":safe(existing.description())),price=new TextField(existing==null?"0.00":existing.prix().toPlainString()),threshold=new TextField(existing==null?"5":String.valueOf(existing.seuil()));ComboBox<Categorie> category=new ComboBox<>();category.getItems().setAll(categories);categories.stream().filter(c->existing!=null&&c.id()==existing.categorieId()).findFirst().ifPresent(category.getSelectionModel()::select);if(existing==null)category.getSelectionModel().selectFirst();GridPane form=formGrid();form.addRow(0,new Label("Nom du produit"),name);form.addRow(1,new Label("Description"),description);form.addRow(2,new Label("Prix unitaire (Ar)"),price);form.addRow(3,new Label("Seuil minimum"),threshold);form.addRow(4,new Label("Catégorie"),category);if(existing==null)form.addRow(5,new Label("Stock initial"),new Label("0 — ajoute le stock avec un mouvement d’entrée"));showInlineForm(existing==null?"Nouveau produit":"Modifier le produit",form,"Enregistrer",()->{try{Categorie cat=category.getValue();BigDecimal amount=new BigDecimal(price.getText().replace(',','.'));int min=Integer.parseInt(threshold.getText());submit(service.enregistrerProduit(existing==null?null:existing.id(),name.getText(),description.getText(),amount,min,cat.id()),"Produit enregistré.",()->{loadProducts();loadDashboard();});}catch(RuntimeException ex){status.setText("Vérifie le nom, le prix, le seuil et la catégorie.");}});}
    private void movementForm(){if(latestProducts.isEmpty()){service.produits("",0,1000).whenComplete((rows,e)->Platform.runLater(()->{if(e!=null)showError(e);else{latestProducts=rows;showMovementForm();}}));}else showMovementForm();}
    private void showMovementForm(){if(latestProducts.isEmpty()){status.setText("Ajoute d’abord un produit actif.");return;}ComboBox<Produit> product=new ComboBox<>();product.getItems().setAll(latestProducts);product.getSelectionModel().selectFirst();ChoiceBox<String> type=new ChoiceBox<>();type.getItems().setAll("ENTREE","SORTIE");type.getSelectionModel().selectFirst();TextField quantity=new TextField("1");TextArea observation=new TextArea();observation.setPrefRowCount(2);GridPane form=formGrid();form.addRow(0,new Label("Produit"),product);form.addRow(1,new Label("Type de mouvement"),type);form.addRow(2,new Label("Quantité"),quantity);form.addRow(3,new Label("Observation"),observation);showInlineForm("Enregistrer un mouvement",form,"Enregistrer",()->{try{Produit p=product.getValue();int units=Integer.parseInt(quantity.getText());submit(service.enregistrerMouvement(p.id(),type.getValue(),units,observation.getText()),"Mouvement enregistré.",()->{loadDashboard();if(page.equals("movement"))loadMovementProducts();if(page.equals("history"))loadHistory();});}catch(RuntimeException ex){status.setText("La quantité doit être un entier positif.");}});}
    private GridPane formGrid(){GridPane g=new GridPane();g.setHgap(14);g.setVgap(12);g.setPrefWidth(480);return g;}
    private void showInlineForm(String heading,Node fields,String saveText,Runnable action){formHeading.setText(heading);formMessage.setText("");formFields.getChildren().setAll(fields);saveFormButton.setText(saveText);saveFormButton.setDisable(false);saveAction=action;setTools(false,false,false,false,false,false);content.getChildren().get(0).setVisible(false);content.getChildren().get(1).setVisible(false);content.getChildren().get(1).setManaged(false);formView.setManaged(true);formView.setVisible(true);}
    @FXML private void saveInlineForm(){if(saveAction!=null)saveAction.run();}
    @FXML private void cancelInlineForm(){cancelInlineFormView();restoreToolbar();if(page.equals("dashboard")){content.getChildren().get(0).setVisible(true);loadDashboard();}else showTable();}
    private void cancelInlineFormView(){if(formView!=null){formView.setVisible(false);formView.setManaged(false);}saveAction=null;}
    private void restoreToolbar(){switch(page){case "categories"->setTools(false,false,true,true,false,true);case "products"->setTools(true,false,true,true,true,false);case "movement"->setTools(false,false,true,false,false,false);case "history"->setTools(false,true,false,false,false,false);case "alerts","dashboard"->setTools(false,false,false,false,false,false);}}
    private void submit(java.util.concurrent.CompletableFuture<Void> operation,String success,Runnable afterSuccess){saveFormButton.setDisable(true);status.setText("Enregistrement…");operation.whenComplete((v,e)->Platform.runLater(()->{saveFormButton.setDisable(false);if(e!=null){showError(e);return;}cancelInlineFormView();restoreToolbar();showTable();status.setText(success);afterSuccess.run();}));}
    private void showError(Throwable error){Throwable e=error instanceof CompletionException&&error.getCause()!=null?error.getCause():error;status.setText(e.getMessage()==null?"Une erreur est survenue.":e.getMessage());}
    private String safe(String value){return value==null?"":value;}
    public void shutdown(){if(refreshTimer!=null)refreshTimer.stop();Async.close();Database.close();}

}
