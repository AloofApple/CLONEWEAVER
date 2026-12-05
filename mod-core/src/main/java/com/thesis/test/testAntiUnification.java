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
    test15();
  }

  private static void runAntiUnification(
    String code1,
    String code2
  ) {
    CallableDeclaration<?> method1 =
      StaticJavaParser.parseMethodDeclaration(code1);
    CallableDeclaration<?> method2 =
      StaticJavaParser.parseMethodDeclaration(code2);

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
    au1Unranked unranked = new au1Unranked(
      hashCons,
      new alNW(1, 0, -1)
    );
    System.out.println("Unranked LCSQ");
    pGen gen = unranked.getGen(
      term1,
      term2,
      1000,
      128
    );
    System.out.println(gen);
    unranked.printSubst();
    unranked.printStore();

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
