package com.thesis.test;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.printer.YamlPrinter;
import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.au1Ranked;
import com.thesis.antiunification.au1Unranked;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermGenerator;
import com.thesis.antiunification.term.TermPrinter;
import com.thesis.antiunification.term.pGen;
import com.thesis.clonedetection.Parser;

/***************************************************************
 * ANTIUNIFICATION MANUAL TESTS
 **************************************************************/

public class testAntiUnification {

  public static void main(String[] args) {
    test17();
  }

  private static void runAntiUnification(
    String code1,
    String code2
  ) {
    CallableDeclaration<?> method1 =
      (CallableDeclaration<?>) StaticJavaParser.parseBodyDeclaration(
        code1
      );
    CallableDeclaration<?> method2 =
      (CallableDeclaration<?>) StaticJavaParser.parseBodyDeclaration(
        code2
      );

    //     YamlPrinter printer = new YamlPrinter(false);
    //
    //     System.out.println("METHOD 1:");
    //     System.out.println(printer.output(method1));

    boolean hashCons = true;
    TermGenerator prod = new TermGenerator(hashCons);
    int maxdepth = Integer.MAX_VALUE;
    Term term1 = Parser.toTerm(method1, prod);
    TermPrinter.print(term1, maxdepth);

    Term term2 = Parser.toTerm(method2, prod);
    TermPrinter.print(term2, maxdepth);

    au1Ranked ranked = new au1Ranked(hashCons);
    au1Unranked unrankedSTM = new au1Unranked(
      hashCons,
      new alSTM()
    );
    au1Unranked unrankedNWnogap = new au1Unranked(
      hashCons,
      new alNW(1, 0, -1)
    );
    System.out.println("Unranked STM");
    pGen gen = unrankedSTM.getGen(term1, term2, 1000, 8);
    System.out.println(gen);
    // unrankedSTM.printSubst();
    // unrankedSTM.printStore();
    //
    System.out.println("Unranked NWnogap");
    gen = unrankedNWnogap.getGen(term1, term2, 1000, 8);
    System.out.println(gen);
    unrankedNWnogap.printSubst();
    unrankedNWnogap.printStore();

    // System.out.println("Ranked");
    // pGen gen = ranked.getGen(term1, term2);
    // System.out.println(gen);
    // ranked.printStore();
    // ranked.printSubst();

    // System.out.println();
    // System.out.println("Unranked STM");
    // pGen gen = unranked.getGen(
    //   term1,
    //   term2,
    //   Integer.MAX_VALUE,
    //   1
    // );
    // System.out.println(gen);
    // unranked.printSubst();
    // unranked.printStore();
  }

  /***************************************************************
   *	TESTCASES
   **************************************************************/

  public static void supresswarnings() {
    benchmark();
    test16();
    test15();
    test14();
    test13();
    test12();
    test11();
    test10();
    test9();
    test8();
    test7();
    test6();
    test5();
    test4();
    test3();
    test2();
    test1();
    test3261();
    test3495();
  }


  private static void benchmark() {
    StringBuilder code1 = new StringBuilder("void test() {");
    StringBuilder code2 = new StringBuilder("void test() {");

    for (int i = 1; i <= 1000; i++) {
      code1.append("int a").append(" = ").append(i).append(";");
      code2
        .append("int a")
        .append(" = ")
        .append(i + 1)
        .append(";");
    }

    code1.append("}");
    code2.append("}");

    CallableDeclaration<?> method1 =
      StaticJavaParser.parseMethodDeclaration(code1.toString());

    CallableDeclaration<?> method2 =
      StaticJavaParser.parseMethodDeclaration(code2.toString());

    boolean hashCons = true;
    int WARMUP = 100;
    double RUNS = 100;

    TermGenerator gen = new TermGenerator(hashCons);
    Term t1 = Parser.toTerm(method1, gen);
    Term t2 = Parser.toTerm(method2, gen);
    au1Unranked auU1 = new au1Unranked(hashCons, new alSTM());

    for (int i = 0; i < WARMUP; i++) {
      auU1.antiunify(t1, t2, 1);
    }

    long start = System.nanoTime();
    for (int i = 0; i < RUNS; i++) {
      auU1.antiunify(t1, t2, 1);
    }
    double avg =
      (System.nanoTime() - start) / RUNS / 1000000000.0;
    System.out.println(
      "hashCons=" + hashCons + " avg=" + avg + " s"
    );

    hashCons = false;

    TermGenerator gen2 = new TermGenerator(hashCons);
    t1 = Parser.toTerm(method1, gen2);
    t2 = Parser.toTerm(method2, gen2);
    auU1 = new au1Unranked(hashCons, new alSTM());

    for (int i = 0; i < WARMUP; i++) {
      auU1.antiunify(t1, t2, 10);
    }

    start = System.nanoTime();
    for (int i = 0; i < RUNS; i++) {
      auU1.antiunify(t1, t2, 10);
    }
    avg = (System.nanoTime() - start) / RUNS / 1000000000.0;
    System.out.println(
      "hashCons=" + hashCons + " avg=" + avg + " s"
    );
  }

  private static void test17() {
    String code1 = """
    private void a() {
        int max = file.getReadCount();
        int pos = -1;
    }
    """;

    String code2 = """
    private void b(){
      while(true) {
        int max = store.getPageCount();
        int pos = 0;
      }
    }
    """;

    runAntiUnification(code1, code2);
  }
  
  // 3582
  private static void test16() {
    String code1 = """
    public BugZillaAssistant(ProgressThread thread, final Throwable exception, final XmlRpcClient client) throws XmlRpcException {
        super("send_bugreport", true);
        rpcClient = client;
        thread.getProgressListener().setCompleted(35);
        if (thread.isCancelled()) {
            return;
        }
        Object[] compVals, severityVals, platformVals, osVals;
        Map<String, String> valQueryMap = new HashMap<String, String>();
        valQueryMap.put("field", "component");
        valQueryMap.put("product_id", "2");
        Map resultMap = (Map) rpcClient.execute("Bug.legal_values", new Object[] { valQueryMap });
        compVals = (Object[]) resultMap.get("values");
        thread.getProgressListener().setCompleted(50);
        if (thread.isCancelled()) {
            return;
        }
        valQueryMap = new HashMap<String, String>();
        valQueryMap.put("field", "severity");
        valQueryMap.put("product_id", "2");
        resultMap = (Map) rpcClient.execute("Bug.legal_values", new Object[] { valQueryMap });
        severityVals = (Object[]) resultMap.get("values");
        thread.getProgressListener().setCompleted(65);
        if (thread.isCancelled()) {
            return;
        }
        valQueryMap = new HashMap<String, String>();
        valQueryMap.put("field", "platform");
        valQueryMap.put("product_id", "2");
        resultMap = (Map) rpcClient.execute("Bug.legal_values", new Object[] { valQueryMap });
        platformVals = (Object[]) resultMap.get("values");
        thread.getProgressListener().setCompleted(80);
        if (thread.isCancelled()) {
            return;
        }
        valQueryMap = new HashMap<String, String>();
        valQueryMap.put("field", "op_sys");
        valQueryMap.put("product_id", "2");
        resultMap = (Map) rpcClient.execute("Bug.legal_values", new Object[] { valQueryMap });
        osVals = (Object[]) resultMap.get("values");
        thread.getProgressListener().setCompleted(95);
        if (thread.isCancelled()) {
            return;
        }
        Collection<AbstractButton> buttons = new LinkedList<AbstractButton>();
        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        final JPanel loginPanel = new JPanel();
        loginPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(GAP, 0, 0, GAP);
        JLabel loginLabel = new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_e_mail.label"));
        loginPanel.add(loginLabel, gbc);
        final JTextField loginName = new JTextField(15);
        loginName.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_e_mail.tip"));
        gbc.gridx = 1;
        gbc.weightx = 1;
        loginPanel.add(loginName, gbc);
        JLabel passwordLabel = new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_password.label"));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        loginPanel.add(passwordLabel, gbc);
        final JPasswordField loginPassword = new JPasswordField(15);
        loginPassword.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_password.tip"));
        gbc.gridx = 1;
        gbc.weightx = 1;
        loginPanel.add(loginPassword, gbc);
        final JCheckBox useAnonymousLogin = new JCheckBox();
        useAnonymousLogin.setText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_as_anonymous.label"));
        useAnonymousLogin.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".login_as_anonymous.tip"));
        useAnonymousLogin.setSelected(false);
        useAnonymousLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
        useAnonymousLogin.setMinimumSize(useAnonymousLogin.getPreferredSize());
        useAnonymousLogin.addItemListener(new ItemListener() {

            @Override
            public void itemStateChanged(ItemEvent e) {
                if (e.getStateChange() == ItemEvent.SELECTED) {
                    loginName.setEditable(false);
                    loginPassword.setEditable(false);
                } else {
                    loginName.setEditable(true);
                    loginPassword.setEditable(true);
                }
            }
        });
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0;
        loginPanel.add(useAnonymousLogin, gbc);
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.gridy = 3;
        gbc.insets = new Insets(GAP * 2, 0, GAP, 0);
        loginPanel.add(new JSeparator(), gbc);
        panel.add(loginPanel);
        final JPanel detailPanel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridwidth = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(GAP, 0, 0, GAP);
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.weighty = 0;
        detailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".component.label") + ":"), c);
        c.gridx = 1;
        c.gridy = 0;
        final JComboBox compBox = new JComboBox(compVals);
        compBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".component.tip"));
        compBox.setSelectedItem("Vega: Processes, data flow  and meta data");
        detailPanel.add(compBox, c);
        c.gridx = 2;
        c.gridy = 0;
        detailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".severity.label") + ":"), c);
        c.gridx = 3;
        c.gridy = 0;
        final JComboBox severityBox = new JComboBox(severityVals);
        severityBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".severity.tip"));
        severityBox.setSelectedItem("normal");
        detailPanel.add(severityBox, c);
        c.gridx = 0;
        c.gridy = 1;
        detailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".platform.label") + ":"), c);
        c.gridx = 1;
        c.gridy = 1;
        final JComboBox platformBox = new JComboBox(platformVals);
        platformBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".platform.tip"));
        detailPanel.add(platformBox, c);
        c.gridx = 2;
        c.gridy = 1;
        detailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".os.label") + ":"), c);
        c.gridx = 3;
        c.gridy = 1;
        final JComboBox osBox = new JComboBox(osVals);
        osBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".os.tip"));
        String os = System.getProperty("os.name");
        if (os.toLowerCase(Locale.ENGLISH).contains("windows")) {
            osBox.setSelectedItem("Windows");
            platformBox.setSelectedItem("PC");
        } else if (os.toLowerCase(Locale.ENGLISH).contains("linux")) {
            osBox.setSelectedItem("Linux");
            platformBox.setSelectedItem("PC");
        } else if (os.toLowerCase(Locale.ENGLISH).contains("mac")) {
            osBox.setSelectedItem("Mac OS");
            platformBox.setSelectedItem("Macintosh");
        } else {
            osBox.setSelectedItem("Other");
            platformBox.setSelectedItem("Other");
        }
        detailPanel.add(osBox, c);
        c.gridx = 4;
        c.gridy = 0;
        c.weightx = 1;
        detailPanel.add(new JLabel(), c);
        c.gridy = 1;
        detailPanel.add(new JLabel(), c);
        c.gridwidth = 5;
        c.gridx = 0;
        c.gridy = 2;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(GAP * 2, 0, GAP, 0);
        detailPanel.add(new JSeparator(), c);
        panel.add(detailPanel);
        final JPanel mailPanel = new JPanel(new GridBagLayout());
        c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(GAP, 0, 0, GAP);
        c.weighty = 0;
        c.weightx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        final JCheckBox addProcessCheckBox = new JCheckBox();
        addProcessCheckBox.setText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".add_process_xml.label"));
        addProcessCheckBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".add_process_xml.tip"));
        addProcessCheckBox.setSelected(true);
        addProcessCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        addProcessCheckBox.setMinimumSize(addProcessCheckBox.getPreferredSize());
        mailPanel.add(addProcessCheckBox, c);
        c.gridx = 1;
        final JCheckBox addSysPropsCheckBox = new JCheckBox();
        addSysPropsCheckBox.setText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".add_system_props.label"));
        addSysPropsCheckBox.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".add_system_props.tip"));
        addSysPropsCheckBox.setSelected(true);
        addSysPropsCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        addSysPropsCheckBox.setMinimumSize(addSysPropsCheckBox.getPreferredSize());
        mailPanel.add(addSysPropsCheckBox, c);
        c.gridx = 2;
        c.weightx = 0.75;
        mailPanel.add(new JLabel(), c);
        c.gridwidth = 3;
        c.fill = GridBagConstraints.BOTH;
        c.gridx = 0;
        c.gridy = 1;
        mailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".summary.label") + ":"), c);
        final JTextField summaryField = new JTextField(15);
        summaryField.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".summary.tip"));
        c.gridy = 2;
        mailPanel.add(summaryField, c);
        c.gridy = 3;
        mailPanel.add(new JLabel(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".description.label") + ":"), c);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionField.addFocusListener(new FocusAdapter() {

            @Override
            public void focusGained(FocusEvent e) {
                if (descriptionField.getText().equals(descriptionText)) {
                    descriptionField.setText("");
                    descriptionField.removeFocusListener(this);
                }
            }
        });
        descriptionField.setToolTipText(I18N.getMessage(I18N.getGUIBundle(), getKey() + ".description.tip"));
        JScrollPane descriptionPane = new ExtendedJScrollPane(descriptionField);
        descriptionPane.setBorder(createBorder());
        descriptionPane.setPreferredSize(new Dimension(400, 400));
        c.gridy = 4;
        c.weighty = 1;
        mailPanel.add(descriptionPane, c);
        c.insets = new Insets(GAP, 0, 0, 0);
        c.gridx = 3;
        c.gridy = 0;
        c.gridheight = 5;
        c.weightx = 0.25;
        c.weighty = 1;
        attachments.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane attachmentPane = new JScrollPane(attachments);
        attachmentPane.setBorder(createBorder());
        attachmentPane.setPreferredSize(new Dimension(150, 400));
        mailPanel.add(attachmentPane, c);
        panel.add(mailPanel);
        buttons.add(new JButton(new ResourceAction("send_bugreport.add_file") {

            private static final long serialVersionUID = 5152169309271935854L;

            @Override
            public void actionPerformed(ActionEvent e) {
                File file = SwingTools.chooseFile(null, null, true, null, null);
                if (file != null) {
                    ((DefaultListModel) attachments.getModel()).addElement(file);
                }
            }
        }));
        buttons.add(new JButton(new ResourceAction("send_bugreport.remove_file") {

            private static final long serialVersionUID = 5353693430346577972L;

            public void actionPerformed(ActionEvent e) {
                if (attachments.getSelectedIndex() >= 0) {
                    ((DefaultListModel) attachments.getModel()).remove(attachments.getSelectedIndex());
                }
            }
        }));
        JButton infoButton = new JButton(new ResourceAction("send_bugreport.info") {

            private static final long serialVersionUID = 2135052418891516027L;

            @Override
            public void actionPerformed(ActionEvent e) {
                BugReportViewerDialog dialog = new BugReportViewerDialog();
                dialog.setInfoText(BugReport.createCompleteBugDescription(descriptionField.getText().trim(), exception, addProcessCheckBox.isSelected(), addSysPropsCheckBox.isSelected()));
                dialog.setVisible(true);
            }
        });
        buttons.add(infoButton);
        submitButton = new JButton(new ResourceAction("send_bugreport.submit") {

            private static final long serialVersionUID = -4559762951458936715L;

            @Override
            public void actionPerformed(ActionEvent e) {
                email = loginName.getText().trim();
                pawo = loginPassword.getPassword();
                String summary = summaryField.getText().trim();
                String description = descriptionField.getText().trim();
                final String version = RapidMiner.getShortVersion();
                if (!useAnonymousLogin.isSelected()) {
                    if (email.length() <= 0) {
                        SwingTools.showVerySimpleErrorMessage("enter_email");
                        return;
                    }
                    if (!email.matches("(.+?)@(.+?)[.](.+?)")) {
                        SwingTools.showVerySimpleErrorMessage("enter_correct_email");
                        return;
                    }
                    boolean noPW = true;
                    for (char c : pawo) {
                        if (c != ' ') {
                            noPW = false;
                            break;
                        }
                    }
                    if (noPW) {
                        SwingTools.showVerySimpleErrorMessage("enter_password");
                        return;
                    }
                } else {
                    email = "bugs@rapid-i.com";
                    pawo = new char[] { '!', 'z', '4', '8', '#', 'H', 'c', '2', '$', '%', 'm', ')', '9', '+', '*', '*' };
                }
                if (summary.length() <= 0) {
                    SwingTools.showVerySimpleErrorMessage("enter_summary");
                    return;
                }
                String[] splitResult = summary.trim().split("\\s");
                if (splitResult.length < 2) {
                    SwingTools.showVerySimpleErrorMessage("enter_descriptive_summary");
                    return;
                }
                if (description.length() <= 0 || description.equals(descriptionText)) {
                    SwingTools.showVerySimpleErrorMessage("enter_description");
                    return;
                }
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop desktop = Desktop.getDesktop();
                        if (desktop.isSupported(Desktop.Action.BROWSE)) {
                            String bugzillaSearchString = "http://bugs.rapid-i.com/buglist.cgi?field0-0-0=attach_data.thedata&type0-0-1=allwordssubstr&field0-0-1=longdesc&query_format=advanced&bug_status=NEW&bug_status=ASSIGNED&bug_status=REOPENED&value0-0-1=" + exception.getMessage() + "&type0-0-0=allwordssubstr&value0-0-0=" + exception.getMessage();
                            URL bugzillaURL = new URL(bugzillaSearchString);
                            URI bugzillaURI = new URI(bugzillaURL.getProtocol(), bugzillaURL.getHost(), bugzillaURL.getPath(), bugzillaURL.getQuery(), null);
                            desktop.browse(bugzillaURI);
                            int returnVal = SwingTools.showConfirmDialog("send_bugreport.check_browser_for_duplicates", ConfirmDialog.YES_NO_OPTION);
                            if (returnVal == ConfirmDialog.NO_OPTION) {
                                return;
                            }
                        }
                    }
                } catch (URISyntaxException e1) {
                } catch (IOException e1) {
                }
                submitButton.setEnabled(false);
                new ProgressThread("send_report_to_bugzilla", false) {

                    @Override
                    public void run() {
                        try {
                            getProgressListener().setTotal(100);
                            ListModel model = attachments.getModel();
                            File[] attachments = new File[model.getSize()];
                            for (int i = 0; i < attachments.length; i++) {
                                attachments[i] = (File) model.getElementAt(i);
                            }
                            getProgressListener().setCompleted(20);
                            XmlRpcClient client = XmlRpcHandler.login(XmlRpcHandler.BUGZILLA_URL, email, pawo);
                            getProgressListener().setCompleted(40);
                            BugReport.createBugZillaReport(client, exception, summaryField.getText().trim(), descriptionField.getText().trim(), String.valueOf(compBox.getSelectedItem()), version, String.valueOf(severityBox.getSelectedItem()), String.valueOf(platformBox.getSelectedItem()), String.valueOf(osBox.getSelectedItem()), RapidMinerGUI.getMainFrame().getProcess(), RapidMinerGUI.getMainFrame().getMessageViewer().getLogMessage(), attachments, addProcessCheckBox.isSelected(), addSysPropsCheckBox.isSelected());
                            getProgressListener().setCompleted(100);
                            SwingTools.showMessageDialog("bugreport_successful");
                            dispose();
                        } catch (XmlRpcException e1) {
                            SwingTools.showVerySimpleErrorMessage("bugreport_xmlrpc_error", e1.getLocalizedMessage());
                        } catch (Exception e2) {
                            LogService.getRoot().warning(e2.getLocalizedMessage());
                            SwingTools.showVerySimpleErrorMessage("bugreport_creation_failed");
                        } finally {
                            getProgressListener().complete();
                            for (int i = 0; i < pawo.length; i++) {
                                pawo[i] = 0;
                            }
                            submitButton.setEnabled(true);
                        }
                    }
                }.start();
            }
        });
        buttons.add(submitButton);
        buttons.add(makeCancelButton());
        layoutDefault(panel, LARGE, buttons);
    }
    """;

    String code2 = """
    public void getFlop() {
            char couleur = 'o';
            int[] pix = new int[54];
            BufferedImage image1 = this.bot.createScreenCapture(new Rectangle(i + 165, j + 97, 3, 18));
            PixelGrabber pg = new PixelGrabber(image1, 0, 0, 3, 18, pix, 0, 3);
            try {
                ImageIO.write(image1, "png", new File("coincoin.png"));
            } catch (IOException e1) {
                e1.printStackTrace();
            }
            try {
                pg.grabPixels();
            } catch (InterruptedException d) {
                System.err.println("en attente des pixels");
            }
            if ((pix[53] >> 8 & 0xFF) == (pix[53] >> 16 & 0xFF) && (pix[53] >> 8 & 0xFF) == (pix[53] >> 0 & 0xFF)) {
                couleur = 's';
            } else if ((pix[53] >> 16 & 0xFF) > (pix[53] >> 8 & 0xFF) && (pix[53] >> 16 & 0xFF) > (pix[53] >> 0 & 0xFF)) {
                couleur = 'h';
            } else if ((pix[53] >> 0 & 0xFF) > (pix[53] >> 16 & 0xFF) && (pix[53] >> 0 & 0xFF) > (pix[53] >> 8 & 0xFF)) {
                couleur = 'd';
            } else {
                couleur = 'c';
            }
            if (pix[7] == -1 && pix[18] == pix[19] && pix[5] == pix[8] && pix[11] == pix[14]) {
                if (pix[20] != -1) {
                    this.flop[0] = new Card('K', couleur);
                } else {
                    this.flop[0] = new Card('J', couleur);
                }
            } else if (pix[15] == pix[18] && pix[3] == -1 && pix[20] != -1 & pix[35] != -1) {
                if (pix[20] == pix[19] && pix[19] == pix[16] && pix[0] != pix[1]) {
                    this.flop[0] = new Card('T', couleur);
                } else if (pix[22] == -1) {
                    if (pix[25] == -1) {
                        this.flop[0] = new Card('9', couleur);
                    } else {
                        this.flop[0] = new Card('5', couleur);
                    }
                } else if (pix[7] == -1) {
                    if (pix[5] != -1) {
                        this.flop[0] = new Card('8', couleur);
                    } else {
                        this.flop[0] = new Card('A', couleur);
                    }
                } else {
                    this.flop[0] = new Card('6', couleur);
                }
            } else if (pix[1] == pix[2] && pix[4] == pix[5] && pix[7] == pix[8] && pix[7] != pix[10]) {
                this.flop[0] = new Card('7', couleur);
            } else if (pix[2] == -1 && pix[15] != pix[16] && pix[4] == -1 && pix[4] == pix[5]) {
                this.flop[0] = new Card('4', couleur);
            } else {
                if (pix[15] == -1 && pix[18] == -1 && pix[14] == -1) {
                    if (pix[7] != -1) {
                        this.flop[0] = new Card('2', couleur);
                    } else {
                        this.flop[0] = new Card('3', couleur);
                    }
                } else if (pix[2] == pix[4] && pix[7] != -1) {
                    this.flop[0] = new Card('Q', couleur);
                }
            }
            image1 = this.bot.createScreenCapture(new Rectangle(i + 197, j + 97, 3, 18));
            pg = new PixelGrabber(image1, 0, 0, 3, 18, pix, 0, 3);
            try {
                pg.grabPixels();
            } catch (InterruptedException d) {
                System.err.println("en attente des pixels");
            }
            if ((pix[53] >> 8 & 0xFF) == (pix[53] >> 16 & 0xFF) && (pix[53] >> 8 & 0xFF) == (pix[53] >> 0 & 0xFF)) {
                couleur = 's';
            } else if ((pix[53] >> 16 & 0xFF) > (pix[53] >> 8 & 0xFF) && (pix[53] >> 16 & 0xFF) > (pix[53] >> 0 & 0xFF)) {
                couleur = 'h';
            } else if ((pix[53] >> 0 & 0xFF) > (pix[53] >> 16 & 0xFF) && (pix[53] >> 0 & 0xFF) > (pix[53] >> 8 & 0xFF)) {
                couleur = 'd';
            } else {
                couleur = 'c';
            }
            if (pix[7] == -1 && pix[18] == pix[19] && pix[5] == pix[8] && pix[11] == pix[14]) {
                if (pix[20] != -1) {
                    this.flop[1] = new Card('K', couleur);
                } else {
                    this.flop[1] = new Card('J', couleur);
                }
            } else if (pix[15] == pix[18] && pix[3] == -1 && pix[20] != -1 & pix[35] != -1) {
                if (pix[20] == pix[19] && pix[19] == pix[16] && pix[0] != pix[1]) {
                    this.flop[1] = new Card('T', couleur);
                } else if (pix[22] == -1) {
                    if (pix[25] == -1) {
                        this.flop[1] = new Card('9', couleur);
                    } else {
                        this.flop[1] = new Card('5', couleur);
                    }
                } else if (pix[7] == -1) {
                    if (pix[5] != -1) {
                        this.flop[1] = new Card('8', couleur);
                    } else {
                        this.flop[1] = new Card('A', couleur);
                    }
                } else {
                    this.flop[1] = new Card('6', couleur);
                }
            } else if (pix[1] == pix[2] && pix[4] == pix[5] && pix[7] == pix[8] && pix[7] != pix[10]) {
                this.flop[1] = new Card('7', couleur);
            } else if (pix[2] == -1 && pix[15] != pix[16] && pix[4] == -1 && pix[4] == pix[5]) {
                this.flop[1] = new Card('4', couleur);
            } else {
                if (pix[15] == -1 && pix[18] == -1 && pix[14] == -1) {
                    if (pix[7] != -1) {
                        this.flop[1] = new Card('2', couleur);
                    } else {
                        this.flop[1] = new Card('3', couleur);
                    }
                } else if (pix[2] == pix[4] && pix[7] != -1) {
                    this.flop[1] = new Card('Q', couleur);
                }
            }
            image1 = this.bot.createScreenCapture(new Rectangle(i + 229, j + 97, 3, 18));
            pg = new PixelGrabber(image1, 0, 0, 3, 18, pix, 0, 3);
            try {
                pg.grabPixels();
            } catch (InterruptedException d) {
                System.err.println("en attente des pixels");
            }
            if ((pix[53] >> 8 & 0xFF) == (pix[53] >> 16 & 0xFF) && (pix[53] >> 8 & 0xFF) == (pix[53] >> 0 & 0xFF)) {
                couleur = 's';
            } else if ((pix[53] >> 16 & 0xFF) > (pix[53] >> 8 & 0xFF) && (pix[53] >> 16 & 0xFF) > (pix[53] >> 0 & 0xFF)) {
                couleur = 'h';
            } else if ((pix[53] >> 0 & 0xFF) > (pix[53] >> 16 & 0xFF) && (pix[53] >> 0 & 0xFF) > (pix[53] >> 8 & 0xFF)) {
                couleur = 'd';
            } else {
                couleur = 'c';
            }
            if (pix[7] == -1 && pix[18] == pix[19] && pix[5] == pix[8] && pix[11] == pix[14]) {
                if (pix[20] != -1) {
                    this.flop[2] = new Card('K', couleur);
                } else {
                    this.flop[2] = new Card('J', couleur);
                }
            } else if (pix[15] == pix[18] && pix[3] == -1 && pix[20] != -1 & pix[35] != -1) {
                if (pix[20] == pix[19] && pix[19] == pix[16] && pix[0] != pix[1]) {
                    this.flop[2] = new Card('T', couleur);
                } else if (pix[22] == -1) {
                    if (pix[25] == -1) {
                        this.flop[2] = new Card('9', couleur);
                    } else {
                        this.flop[2] = new Card('5', couleur);
                    }
                } else if (pix[7] == -1) {
                    if (pix[5] != -1) {
                        this.flop[2] = new Card('8', couleur);
                    } else {
                        this.flop[2] = new Card('A', couleur);
                    }
                } else {
                    this.flop[2] = new Card('6', couleur);
                }
            } else if (pix[1] == pix[2] && pix[4] == pix[5] && pix[7] == pix[8] && pix[7] != pix[10]) {
                this.flop[2] = new Card('7', couleur);
            } else if (pix[2] == -1 && pix[15] != pix[16] && pix[4] == -1 && pix[4] == pix[5]) {
                this.flop[2] = new Card('4', couleur);
            } else {
                if (pix[15] == -1 && pix[18] == -1 && pix[14] == -1) {
                    if (pix[7] != -1) {
                        this.flop[2] = new Card('2', couleur);
                    } else {
                        this.flop[2] = new Card('3', couleur);
                    }
                } else if (pix[2] == pix[4] && pix[7] != -1) {
                    this.flop[2] = new Card('Q', couleur);
                }
            }
        }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test15() {
    String code1 = """
    private static void compress(String eName, byte[] data, ZipOutputStream out, String basedir) throws IOException {
        ZipEntry entry = new ZipEntry(basedir + new String(eName.getBytes(), "utf-8"));
        out.putNextEntry(entry);
        IOUtils.write(data, out);
    }
    """;

    String code2 = """
    private static int gcd(int a, int b) {
        while (b != 0) {
            int tmp = a % b;
            a = b;
            b = tmp;
        }
        return a;
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test14() {
    String code1 = """
    private void backupDiskFile() {
        int pos = -1;
        int max = file.getReadCount();
    }
    """;

    String code2 = """
    private void backupPageStore(){
        int max = store.getPageCount();
        int pos = 0;
    }
    """;

    runAntiUnification(code1, code2);
  }

  // number of alignments explodes...
  private static void test3261() {
    String code1 = """
    public static void main(String argv[]) {
        example.setIvar(42);
        example.setSvar((short) -31000);
        example.setLvar(65537);
        example.setUivar(123456);
        example.setUsvar(61000);
        example.setUlvar(654321);
        example.setScvar((byte) -13);
        example.setUcvar((short) 251);
        example.setCvar('S');
        example.setFvar((float) 3.14159);
        example.setDvar(2.1828);
        example.setStrvar("Hello World");
        example.setCstrvar("Goodbye");
        example.setIptrvar(example.new_int(37));
        example.setPtptr(example.new_Point(37, 42));
        example.setName("Bill");
        System.out.println("Variables (values printed from Java)");
        System.out.println("ivar      =" + example.getIvar());
        System.out.println("svar      =" + example.getSvar());
        System.out.println("lvar      =" + example.getLvar());
        System.out.println("uivar     =" + example.getUivar());
        System.out.println("usvar     =" + example.getUsvar());
        System.out.println("ulvar     =" + example.getUlvar());
        System.out.println("scvar     =" + example.getScvar());
        System.out.println("ucvar     =" + example.getUcvar());
        System.out.println("fvar      =" + example.getFvar());
        System.out.println("dvar      =" + example.getDvar());
        System.out.println("cvar      =" + (char) example.getCvar());
        System.out.println("strvar    =" + example.getStrvar());
        System.out.println("cstrvar   =" + example.getCstrvar());
        System.out.println("iptrvar   =" + Long.toHexString(SWIGTYPE_p_int.getCPtr(example.getIptrvar())));
        System.out.println("name      =" + example.getName());
        System.out.println("ptptr     =" + Long.toHexString(SWIGTYPE_p_Point.getCPtr(example.getPtptr())) + example.Point_print(example.getPtptr()));
        System.out.println("pt        =" + Long.toHexString(SWIGTYPE_p_Point.getCPtr(example.getPt())) + example.Point_print(example.getPt()));
        System.out.println("Variables (values printed from C)");
        example.print_vars();
        System.out.println("Now I'm going to try and modify some read only variables");
        System.out.println("     Trying to set 'path'");
        try {
            Method m = example.class.getDeclaredMethod("setPath", new Class[] { String.class });
            m.invoke(example.class, new Object[] { "Whoa!" });
            System.out.println("Hey, what's going on?!?! This shouldn't work");
        } catch (NoSuchMethodException e) {
            System.out.println("Good.");
        } catch (Throwable t) {
            System.out.println("You shouldn't see this!");
        }
        System.out.println("     Trying to set 'status'");
        try {
            Method m = example.class.getDeclaredMethod("setStatus", new Class[] { Integer.class });
            m.invoke(example.class, new Object[] { new Integer(0) });
            System.out.println("Hey, what's going on?!?! This shouldn't work");
        } catch (NoSuchMethodException e) {
            System.out.println("Good.");
        } catch (Throwable t) {
            System.out.println("You shouldn't see this!");
        }
        System.out.println("I'm going to try and update a structure variable.");
        example.setPt(example.getPtptr());
        System.out.println("The new value is");
        example.pt_print();
        System.out.println("You should see the value" + example.Point_print(example.getPtptr()));
    }
    """;

    String code2 = """
    public static void main(String args[]) throws FileNotFoundException {
        LDACmdOption ldaOption = new LDACmdOption();
        ldaOption.inf = true;
        ldaOption.dir = "D:/programs/eclipse/workspace/testproject/src/model/jgibblda/models/";
        ldaOption.modelName = "model-final";
        ldaOption.niters = 100;
        Inferencer inferencer = new Inferencer();
        inferencer.init(ldaOption);
        ldaOption.dfile = "newdocs.dat";
        Model newModel = inferencer.inference();
        double[][] sim = new double[newModel.M][newModel.M];
        double s1;
        double s2;
        double s3;
        for (int m = 0; m < newModel.M; m++) {
            for (int j = m + 1; j < newModel.M; j++) {
                s1 = 0;
                s2 = 0;
                s3 = 0;
                for (int k = 0; k < newModel.K; k++) {
                    s1 += newModel.theta[m][k] * newModel.theta[j][k];
                    s2 += Math.sqrt(newModel.theta[m][k] * newModel.theta[m][k]);
                    s3 += Math.sqrt(newModel.theta[j][k] * newModel.theta[j][k]);
                }
                double a = s1 / (s2 * s3);
                sim[m][j] = a;
            }
        }
        for (int i = 0; i < newModel.K; i++) {
            sim[i][i] = 1;
            for (int j = 0; j < i - 1; j++) {
                sim[i][j] = sim[j][i];
            }
        }
        sim[1][0] = sim[0][1];
        PrintWriter q = new PrintWriter(new FileOutputStream("D:/programs/eclipse/workspace/testproject/src/model/jgibblda/models/cosinesim.out"), true);
        for (int i = 0; i < newModel.M; i++) {
            for (int j = 0; j < newModel.M; j++) {
                q.print(sim[i][j] + " ");
            }
            q.println("");
        }
        System.out.println("similarity calculation completed");
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test3495() {
    // THE ISSUE IS THE REUSE OF THE SIMPLENAME
    // RETURNVAL AND SETTER
    String code1 = """
        public void actionPerformed(ActionEvent event) {
            if (event.getSource() == pnl1_btnCellname) {
                pnl1_txtCellname.setForeground(Color.black);
                xecl.chooser.setDialogTitle("Select the Cell's name");
                String path = "";
                if (!pnl1_txtWorkspace.getText().equals("")) {
                    path += pnl1_txtWorkspace.getText();
                    if (!pnl1_txtLibname.getText().equals("")) path += xecl.dirsep + pnl1_txtLibname.getText();
                }
                if (path.equals("")) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(path));
                xecl.chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    File Cell, Lib, Workspace;
                    Cell = xecl.chooser.getSelectedFile();
                    Lib = xecl.chooser.getCurrentDirectory();
                    Workspace = xecl.chooser.getCurrentDirectory();
                    pnl1_txtCellname.setText(Cell.getName());
                    pnl1_txtLibname.setText(Lib.getName());
                    pnl1_txtWorkspace.setText(Workspace.getParent());
                    xecl.tabOptionEcl[Const.VCCCELL] = true;
                    xecl.tabOptionEcl[Const.VCCLIB] = true;
                    xecl.tabOptionEcl[Const.WORKSPACE] = true;
                }
            }
            if (event.getSource() == pnl1_btnLibname) {
                pnl1_txtLibname.setForeground(Color.black);
                String path = "";
                if (!pnl1_txtWorkspace.getText().equals("")) path += pnl1_txtWorkspace.getText();
                if (path.equals("")) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(path));
                xecl.chooser.setDialogTitle("Select the Lib's name");
                xecl.chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    File Lib, Workspace;
                    Lib = xecl.chooser.getSelectedFile();
                    Workspace = xecl.chooser.getCurrentDirectory();
                    pnl1_txtLibname.setText(Lib.getName());
                    pnl1_txtWorkspace.setText(Workspace.getPath());
                    xecl.tabOptionEcl[Const.VCCLIB] = true;
                    xecl.tabOptionEcl[Const.WORKSPACE] = true;
                }
            }
            if (event.getSource() == pnl1_btnWorkspace) {
                pnl1_txtWorkspace.setForeground(Color.black);
                if (xecl.Vcc_strWorkspace == null) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(xecl.Vcc_strWorkspace));
                xecl.chooser.setDialogTitle("Select the workspace's name");
                xecl.chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    File Workspace;
                    Workspace = xecl.chooser.getSelectedFile();
                    pnl1_txtWorkspace.setText(Workspace.toString());
                    xecl.tabOptionEcl[Const.WORKSPACE] = true;
                }
            }
            if (event.getSource() == pnl3_btnMainmodule) {
                pnl3_txtMainmodule.setForeground(Color.black);
                String path = "";
                if (!pnl1_txtWorkspace.getText().equals("")) {
                    path += pnl1_txtWorkspace.getText();
                    if (!pnl1_txtLibname.getText().equals("")) {
                        path += xecl.dirsep + pnl1_txtLibname.getText();
                        if (!pnl1_txtCellname.getText().equals("")) path += xecl.dirsep + pnl1_txtCellname.getText();
                    }
                }
                if (path == null) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(path));
                xecl.chooser.setDialogTitle("Select the Mainmodule's name");
                xecl.chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    pnl3_txtMainmodule.setText(xecl.chooser.getSelectedFile().getName());
                    xecl.Vcc_strMainmodule = pnl3_txtMainmodule.getText();
                    xecl.tabOptionEcl[Const.MAINMODULE] = true;
                }
            }
            if (event.getSource() == pnl1_btnDfttypelib) {
                pnl1_txtDfttypelib.setForeground(Color.black);
                String path = "";
                if (!pnl1_txtWorkspace.getText().equals("")) {
                    path += pnl1_txtWorkspace.getText();
                    if (!pnl1_txtLibname.getText().equals("")) {
                        path += xecl.dirsep + pnl1_txtLibname.getText();
                        if (!pnl1_txtCellname.getText().equals("")) path += xecl.dirsep + pnl1_txtCellname.getText();
                    }
                }
                if (path == null) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(path));
                xecl.chooser.setDialogTitle("Select the user-defineds for all types");
                xecl.chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    pnl1_txtDfttypelib.setText(xecl.chooser.getSelectedFile().getName());
                    xecl.Vcc_strDfttypelib = pnl1_txtDfttypelib.getText();
                    xecl.tabOptionEcl[Const.DEFAULTTYPELIB] = true;
                }
            }
            if (event.getSource() == pnl1_btnTypelib) {
                this.setModal(false);
                xecl_I_D_OptDlg dlgTypelib = new xecl_I_D_OptDlg(xecl.f, Const.TYPELIB);
                dlgTypelib.setModal(true);
                dlgTypelib.setVisible(true);
                this.setModal(true);
            }
            if (event.getSource() == pnl1_btnTypelibfile) {
                pnl1_txtTypelibfile.setForeground(Color.black);
                pnl1_txtTypelibfile.setForeground(Color.black);
                String path = "";
                if (!pnl1_txtWorkspace.getText().equals("")) {
                    path += pnl1_txtWorkspace.getText();
                    if (!pnl1_txtLibname.getText().equals("")) {
                        path += xecl.dirsep + pnl1_txtLibname.getText();
                        if (!pnl1_txtCellname.getText().equals("")) path += xecl.dirsep + pnl1_txtCellname.getText();
                    }
                }
                if (path == null) xecl.chooser.setCurrentDirectory(new File("")); else xecl.chooser.setCurrentDirectory(new File(path));
                xecl.chooser.setDialogTitle("Select the user-defined type");
                xecl.chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
                int ret = xecl.chooser.showOpenDialog(xecl.f);
                if (xecl.chooser.getSelectedFile() != null && ret == 0) {
                    pnl1_txtTypelibfile.setText(xecl.chooser.getSelectedFile().getName());
                    xecl.tabOptionEcl[Const.TYPELIBFILE] = true;
                    xecl.Vcc_strTypelibfile = pnl1_txtTypelibfile.getText();
                }
            }
            if (event.getSource() == pnl4_btnCANCEL) {
                ExitCancel();
            }
            if (event.getSource() == pnl4_btnOK) {
                ExitOk();
            }
        }
    """;

    String code2 = """
    public void MNewProject(JFrame par, String projFileName, int msg) {
        super(par, true);
        m_dialogOK = false;
        setSize(650, 500);
        m_projRoot = "";
        m_projInternal = "";
        m_projName = "";
        m_srcRoot = "";
        m_locRoot = "";
        m_glosRoot = "";
        m_tmRoot = "";
        m_message = msg;
        m_browseTarget = 0;
        m_messageLabel = new JLabel();
        Box bMes = Box.createHorizontalBox();
        bMes.add(m_messageLabel);
        bMes.add(Box.createHorizontalGlue());
        m_projNameLabel = new JLabel();
        Box bName = Box.createHorizontalBox();
        bName.add(m_projNameLabel);
        bName.add(Box.createHorizontalGlue());
        m_projNameField = new JTextField();
        m_projRootLabel = new JLabel();
        Box bProj = Box.createHorizontalBox();
        bProj.add(m_projRootLabel);
        bProj.add(Box.createHorizontalGlue());
        m_projRootField = new JTextField();
        m_projRootField.setEditable(false);
        m_projInternalLabel = new JLabel();
        Box bInternal = Box.createHorizontalBox();
        bInternal.add(m_projInternalLabel);
        bInternal.add(Box.createHorizontalGlue());
        m_projInternalField = new JTextField();
        m_projInternalField.setEditable(false);
        m_srcRootLabel = new JLabel();
        Box bSrc = Box.createHorizontalBox();
        bSrc.add(m_srcRootLabel);
        bSrc.add(Box.createHorizontalGlue());
        m_srcBrowse = new JButton();
        bSrc.add(m_srcBrowse);
        m_srcRootField = new JTextField();
        m_srcRootField.setEditable(false);
        m_locRootLabel = new JLabel();
        Box bLoc = Box.createHorizontalBox();
        bLoc.add(m_locRootLabel);
        bLoc.add(Box.createHorizontalGlue());
        m_locBrowse = new JButton();
        bLoc.add(m_locBrowse);
        m_locRootField = new JTextField();
        m_locRootField.setEditable(false);
        m_glosRootLabel = new JLabel();
        Box bGlos = Box.createHorizontalBox();
        bGlos.add(m_glosRootLabel);
        bGlos.add(Box.createHorizontalGlue());
        m_glosBrowse = new JButton();
        bGlos.add(m_glosBrowse);
        m_glosRootField = new JTextField();
        m_glosRootField.setEditable(false);
        m_tmRootLabel = new JLabel();
        Box bTM = Box.createHorizontalBox();
        bTM.add(m_tmRootLabel);
        bTM.add(Box.createHorizontalGlue());
        m_tmBrowse = new JButton();
        bTM.add(m_tmBrowse);
        m_tmRootField = new JTextField();
        m_tmRootField.setEditable(false);
        m_okButton = new JButton();
        m_cancelButton = new JButton();
        Box b = Box.createVerticalBox();
        b.add(bMes);
        b.add(bName);
        b.add(m_projNameField);
        b.add(bProj);
        b.add(m_projRootField);
        b.add(bInternal);
        b.add(m_projInternalField);
        b.add(bSrc);
        b.add(m_srcRootField);
        b.add(bLoc);
        b.add(m_locRootField);
        b.add(bGlos);
        b.add(m_glosRootField);
        b.add(bTM);
        b.add(m_tmRootField);
        getContentPane().add(b, "North");
        Box b2 = Box.createHorizontalBox();
        b2.add(Box.createHorizontalGlue());
        b2.add(m_cancelButton);
        b2.add(Box.createHorizontalStrut(5));
        b2.add(m_okButton);
        getContentPane().add(b2, "South");
        m_okButton.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                doOK();
            }
        });
        m_cancelButton.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                doCancel();
            }
        });
        m_srcBrowse.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                m_browseTarget = 1;
                doBrowseDirectoy();
            }
        });
        m_locBrowse.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                m_browseTarget = 2;
                doBrowseDirectoy();
            }
        });
        m_glosBrowse.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                m_browseTarget = 3;
                doBrowseDirectoy();
            }
        });
        m_tmBrowse.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {
                m_browseTarget = 4;
                doBrowseDirectoy();
            }
        });
        if (projFileName == null) {
            JFileChooser jfc = new JFileChooser();
            String label;
            label = OStrings.PP_SAVE_PROJECT_FILE;
            jfc.setDialogTitle(label);
            int val = jfc.showOpenDialog(this);
            if (val == JFileChooser.APPROVE_OPTION) {
                m_projFile = jfc.getSelectedFile().getAbsolutePath();
                if ((m_projFile == null) || (m_projFile.equals(""))) {
                    m_dialogCancelled = true;
                    return;
                }
                if (m_projFile.endsWith(OConsts.PROJ_EXTENSION) == false) {
                    m_projFile += OConsts.PROJ_EXTENSION;
                }
            } else {
                m_dialogCancelled = true;
                return;
            }
            File projDir = jfc.getCurrentDirectory();
            m_projRoot = projDir.getAbsolutePath();
            m_projRoot = verifyPathString(m_projRoot, "");
        } else {
            m_projFile = projFileName;
            m_projRoot = m_projFile.substring(0, m_projFile.lastIndexOf(File.separator));
            m_projRoot = verifyPathString(m_projRoot, "");
        }
        m_projBase = m_projFile.substring(0, m_projFile.lastIndexOf("."));
        m_projInternal = m_projRoot + OConsts.DEFAULT_INTERNAL;
        m_srcRoot = m_projRoot + OConsts.DEFAULT_SRC;
        m_locRoot = m_projRoot + OConsts.DEFAULT_LOC;
        m_glosRoot = m_projRoot + OConsts.DEFAULT_GLOS;
        m_tmRoot = m_projRoot + OConsts.DEFAULT_TM;
        m_projRootField.setText(m_projRoot);
        m_projInternalField.setText(m_projInternal);
        m_srcRootField.setText(m_srcRoot);
        m_locRootField.setText(m_locRoot);
        m_glosRootField.setText(m_glosRoot);
        m_tmRootField.setText(m_tmRoot);
        updateUIText();
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test13() {
    // THE ISSUE IS THE REUSE OF THE SIMPLENAME
    // RETURNVAL AND SETTER
    String code1 = """
    protected void UploadFile() {
          int returnVal = chooserSave.showOpenDialog(this);
          if (returnVal != JFileChooser.APPROVE_OPTION) {
              return;
          }
          if (FTPConnection.GetStatus() != 4) {
              FTPConnection.SetStatus(2);
          }
      }
    """;

    String code2 = """
    private void loadProperty(){
          final Method setter = propDescr.getWriteMethod();
          if (setter != null) {
              final Class parmType = setter.getParameterTypes()[0];
          }
      }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test12() {
    // THE ISSUE IS THE REUSE OF THE SIMPLENAME
    // RETURNVAL AND SETTER
    String code1 = """
    protected void UploadFile() {
          int returnVal = chooserSave.showOpenDialog(this);
          if (returnVal != JFileChooser.APPROVE_OPTION) {
              return;
          }
          if (FTPConnection.GetStatus() == 4) {
              FTPConnection.SetStatus(2);
          }
      }
    """;

    String code2 = """
    private void loadProperty(){
          final Method setter = propDescr.getWriteMethod();
          if (setter != null) {
              final Class parmType = setter.getParameterTypes()[0];
          }
      }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test11() {
    String code1 = """
    public void test() {
        int i = 0;
        i += 1;
        f(i);
    }

    """;

    String code2 = """
    public void test() {
        int i = 0;
        i += 1;
        f(i);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test10() {
    String code1 = """
    public void loadSourceCode() {
    	int length = MAX_SOURCE_LENGTH;
    	try {
    		File file = new File(filename);
    		length = (int) file.length();
    	} catch (SecurityException ex) {
    	}
    	char[] buff = new char[length];
    	InputStream is;
    	InputStreamReader isr;
    	CodeViewer cv = new CodeViewer();
    	URL url;
    	try {
    		url = getClass().getResource(filename);
    		is = url.openStream();
    		isr = new InputStreamReader(is);
    		BufferedReader reader = new BufferedReader(isr);
    		sourceCode = new String("<html><pre>");
    		String line = reader.readLine();
    		while (line != null) {
    			sourceCode += cv.syntaxHighlight(line) + " ";
    			line = reader.readLine();
    		}
    		sourceCode += "</pre></html>";
    	} catch (Exception ex) {
    		sourceCode = getString("SourceCode.error");
    	}
    }
    				""";

    String code2 = """
    void addDataFromURL(URL theurl) {
    	String line;
    	InputStream in = null;
    	try {
    		in = theurl.openStream();
    		BufferedReader data = new BufferedReader(new InputStreamReader(in));
    		while ((line = data.readLine()) != null) {
    			thetext.append(line + "\");
    		}
    	} catch (Exception e) {
    		System.out.println(e.toString());
    		thetext.append(theurl.toString());
    	}
    	try {
    		in.close();
    	} catch (Exception e) {
    	}
    }
    				""";

    runAntiUnification(code1, code2);
  }

  private static void test9() {
    String code1 = """
    private static void copyFile(final File from, final File to) throws IOException {
        final FileChannel in = new FileInputStream(from).getChannel();
        final FileChannel out = new FileOutputStream(to).getChannel();
        in.transferTo(0, in.size(), out);
    }
    """;

    String code2 = """
    private static void copyFile(File src, File dst) throws IOException {
        FileChannel in = new FileInputStream(src).getChannel();
        FileChannel out = new FileOutputStream(dst).getChannel();
        in.transferTo(0, in.size(), out);
        in.close();
        out.close();
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test8() {
    String code1 = """
        protected void copy(InputStream inputs, OutputStream outputs) throws IOException {
            IOUtils.copy(inputs, outputs);
        }

    """;

    String code2 = """
        protected void copy(Reader reader, OutputStream outputs) throws IOException {
            IOUtils.copy(reader, outputs);
        }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test7() {
    String code1 = """
    @Override
    protected FTPClient ftpConnect() throws SocketException, IOException, NoSuchAlgorithmException {
        FilePathItem fpi = getFilePathItem();
        FTPClient f = new FTPSClient();
        f.connect(fpi.getHost());
        f.login(fpi.getUsername(), fpi.getPassword());
        return f;
    }
    """;

    String code2 = """
    public void execute() {
        checkInput();
        try {
            client = new FTPClient();
            log("Connecting to " + ftpServer, Project.MSG_INFO);
            client.connect(ftpServer, ftpPort);
            checkFtpCode(client, "FTP server refused connection:");
            log("Connected", Project.MSG_INFO);
            log("Logging in", Project.MSG_INFO);
            if (!client.login(username, password)) {
                log("Login failed: " + client.getReplyString(), Project.MSG_ERR);
            }
            log("Login successful", Project.MSG_INFO);
            client.enterLocalPassiveMode();
            checkFtpCode(client, "Couldn't change connection type to passive: ");
            log("Changed to passive mode.", Project.MSG_VERBOSE);
            client.changeWorkingDirectory(remoteDir);
            checkFtpCode(client, "Can't change to directory: " + remoteDir);
            log("Listing FTP files", Project.MSG_INFO);
            for (int i = 0; i < remoteFileStrings.length; i++) {
                remoteFilePatterns = makePattern(remoteFileStrings[i]);
                numDir = remoteFilePatterns.length - 1;
                log("Setting number of directories to: " + numDir, Project.MSG_VERBOSE);
                FTPFile[] files = client.listFiles(remoteDir);
                files = followSymLink(client, files);
                log("# of files in " + remoteDir + " is " + files.length, Project.MSG_VERBOSE);
                scanDir(0, numDir, files, null);
            }
            bw.flush();
            bw.close();
        } catch (IOException ioe) {
            if (client.isConnected()) {
                try {
                    client.disconnect();
                } catch (IOException iof) {
                }
            }
            log("Could not connect to " + ftpServer + " " + ioe.getMessage(), Project.MSG_ERR);
        }
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test6() {
    String code1 = """
    public void x() {
        f(a);
        f(a);
        g(y);
    }
    """;

    String code2 = """
    public void x(){
        f(x);
        g(x);
        f(a);
        f(a);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test5() {
    String code1 = """
    public void x() {
        f(a);
        f(b);
        x++;
    }
    """;

    String code2 = """
    public void x(){
        g(n);
        f(b);
        x++;
        x++;
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test4() {
    String code1 = """
    public void x() {
        f(a);
        f(b);
        f(b);
    }
    """;

    String code2 = """
    public void x(){
        f(b);
        f(b);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test2() {
    String code1 = """
    public void mouseClicked(MouseEvent me) {
    if (Desktop.isDesktopSupported()) {
        Desktop desktop = Desktop.getDesktop();
    try {
        desktop.browse(new URI("URI1"));
    } catch (Exception e) {
        log.log(Level.WARNING, "MSG1: " + e.getMessage());
    } } }
    """;

    String code2 = """
    public static void openFileInDesktopApp(File file) throws IOException {
        Desktop desktop = Desktop.getDesktop();
    if(Desktop.isDesktopSupported()) {
        desktop.open(file); // is not opening an URI
    } else {
        throw new UnsupportedOperationException("MSG3");
    } }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test3() {
    String code1 = """
    public void add(int x, int y) {
        if(x) {
            x++;
        } else if (y) {
            x++;
        } else {
            x++;
        }
    }
    """;

    String code2 = """
    public void add(int b, int c) {
        if(x) {
            x++;
        } else if (y) {
            x++;
        } else {
            x++;
        }
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test1() {
    String code1 = """
    public void add() {
        int x1 = x;
        int x2 = y;
        int x3 = z;
    }
    """;

    String code2 = """
    public void add() {
        int y1 = x;
        int y2 = y;
        int y3 = z;
    }
    """;

    runAntiUnification(code1, code2);
  }
}
