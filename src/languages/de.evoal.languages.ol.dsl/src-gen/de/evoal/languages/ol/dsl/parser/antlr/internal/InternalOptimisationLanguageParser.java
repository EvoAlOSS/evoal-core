package de.evoal.languages.ol.dsl.parser.antlr.internal;

import org.eclipse.xtext.*;
import org.eclipse.xtext.parser.*;
import org.eclipse.xtext.parser.impl.*;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.xtext.parser.antlr.AbstractInternalAntlrParser;
import org.eclipse.xtext.parser.antlr.XtextTokenStream;
import org.eclipse.xtext.parser.antlr.XtextTokenStream.HiddenTokens;
import org.eclipse.xtext.parser.antlr.AntlrDatatypeRuleToken;
import de.evoal.languages.ol.dsl.services.OptimisationLanguageGrammarAccess;



import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
@SuppressWarnings("all")
public class InternalOptimisationLanguageParser extends AbstractInternalAntlrParser {
    public static final String[] tokenNames = new String[] {
        "<invalid>", "<EOR>", "<DOWN>", "<UP>", "RULE_STRING", "RULE_DOUBLE", "RULE_INT", "RULE_ID", "RULE_QUOTED_ID", "RULE_DIGIT", "RULE_EXPONENT", "RULE_ML_COMMENT", "RULE_SL_COMMENT", "RULE_WS", "RULE_ANY_OTHER", "'module'", "'{'", "'}'", "'specify'", "'search'", "'for'", "','", "'map'", "'with'", "'and'", "'given'", "'maximise'", "'minimise'", "'optimise'", "'towards'", "'target'", "'configure'", "'document'", "':='", "';'", "'OR'", "'XOR'", "'AND'", "'!'", "'^'", "'('", "')'", "'['", "']'", "'path'", "'self'", "'.'", "'data'", "'instance'", "'\\u00B5'", "'\\u03BC'", "'true'", "'false'", "'import'", "'from'", "'>'", "'>='", "'='", "'!='", "'<='", "'<'", "'+'", "'-'", "'*'", "'/'", "'%'"
    };
    public static final int T__50=50;
    public static final int T__19=19;
    public static final int T__15=15;
    public static final int T__59=59;
    public static final int T__16=16;
    public static final int T__17=17;
    public static final int T__18=18;
    public static final int T__55=55;
    public static final int T__56=56;
    public static final int T__57=57;
    public static final int T__58=58;
    public static final int T__51=51;
    public static final int T__52=52;
    public static final int T__53=53;
    public static final int T__54=54;
    public static final int T__60=60;
    public static final int T__61=61;
    public static final int RULE_ID=7;
    public static final int RULE_QUOTED_ID=8;
    public static final int RULE_DIGIT=9;
    public static final int T__26=26;
    public static final int T__27=27;
    public static final int T__28=28;
    public static final int RULE_INT=6;
    public static final int T__29=29;
    public static final int T__22=22;
    public static final int RULE_ML_COMMENT=11;
    public static final int T__23=23;
    public static final int T__24=24;
    public static final int T__25=25;
    public static final int T__62=62;
    public static final int T__63=63;
    public static final int T__20=20;
    public static final int T__64=64;
    public static final int T__21=21;
    public static final int T__65=65;
    public static final int RULE_STRING=4;
    public static final int RULE_SL_COMMENT=12;
    public static final int T__37=37;
    public static final int RULE_DOUBLE=5;
    public static final int T__38=38;
    public static final int T__39=39;
    public static final int T__33=33;
    public static final int T__34=34;
    public static final int T__35=35;
    public static final int T__36=36;
    public static final int EOF=-1;
    public static final int T__30=30;
    public static final int T__31=31;
    public static final int T__32=32;
    public static final int RULE_WS=13;
    public static final int RULE_ANY_OTHER=14;
    public static final int RULE_EXPONENT=10;
    public static final int T__48=48;
    public static final int T__49=49;
    public static final int T__44=44;
    public static final int T__45=45;
    public static final int T__46=46;
    public static final int T__47=47;
    public static final int T__40=40;
    public static final int T__41=41;
    public static final int T__42=42;
    public static final int T__43=43;

    // delegates
    // delegators


        public InternalOptimisationLanguageParser(TokenStream input) {
            this(input, new RecognizerSharedState());
        }
        public InternalOptimisationLanguageParser(TokenStream input, RecognizerSharedState state) {
            super(input, state);
             
        }
        

    public String[] getTokenNames() { return InternalOptimisationLanguageParser.tokenNames; }
    public String getGrammarFileName() { return "InternalOptimisationLanguage.g"; }



    /*
      This grammar contains a lot of empty actions to work around a bug in ANTLR.
      Otherwise the ANTLR tool will create synpreds that cannot be compiled in some rare cases.
    */

     	private OptimisationLanguageGrammarAccess grammarAccess;

        public InternalOptimisationLanguageParser(TokenStream input, OptimisationLanguageGrammarAccess grammarAccess) {
            this(input);
            this.grammarAccess = grammarAccess;
            registerRules(grammarAccess.getGrammar());
        }

        @Override
        protected String getFirstRuleName() {
        	return "OptimisationModelRule";
       	}

       	@Override
       	protected OptimisationLanguageGrammarAccess getGrammarAccess() {
       		return grammarAccess;
       	}




    // $ANTLR start "entryRuleOptimisationModelRule"
    // InternalOptimisationLanguage.g:72:1: entryRuleOptimisationModelRule returns [EObject current=null] : iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF ;
    public final EObject entryRuleOptimisationModelRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOptimisationModelRule = null;


        try {
            // InternalOptimisationLanguage.g:72:62: (iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF )
            // InternalOptimisationLanguage.g:73:2: iv_ruleOptimisationModelRule= ruleOptimisationModelRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOptimisationModelRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOptimisationModelRule=ruleOptimisationModelRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOptimisationModelRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleOptimisationModelRule"


    // $ANTLR start "ruleOptimisationModelRule"
    // InternalOptimisationLanguage.g:79:1: ruleOptimisationModelRule returns [EObject current=null] : ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' ) ;
    public final EObject ruleOptimisationModelRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_6=null;
        EObject lv_imports_0_0 = null;

        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_problem_4_0 = null;

        EObject lv_algorithm_5_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:85:2: ( ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' ) )
            // InternalOptimisationLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' )
            {
            // InternalOptimisationLanguage.g:86:2: ( ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}' )
            // InternalOptimisationLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )* otherlv_1= 'module' ( (lv_name_2_0= ruleQualifiedName ) ) otherlv_3= '{' ( (lv_problem_4_0= ruleProblemRule ) )? ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )? otherlv_6= '}'
            {
            // InternalOptimisationLanguage.g:87:3: ( (lv_imports_0_0= ruleImportRule ) )*
            loop1:
            do {
                int alt1=2;
                int LA1_0 = input.LA(1);

                if ( (LA1_0==53) ) {
                    alt1=1;
                }


                switch (alt1) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    {
            	    // InternalOptimisationLanguage.g:88:4: (lv_imports_0_0= ruleImportRule )
            	    // InternalOptimisationLanguage.g:89:5: lv_imports_0_0= ruleImportRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getImportsImportRuleParserRuleCall_0_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_3);
            	    lv_imports_0_0=ruleImportRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"imports",
            	      						lv_imports_0_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.ImportRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop1;
                }
            } while (true);

            otherlv_1=(Token)match(input,15,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getOptimisationModelRuleAccess().getModuleKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:110:3: ( (lv_name_2_0= ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:111:4: (lv_name_2_0= ruleQualifiedName )
            // InternalOptimisationLanguage.g:112:5: lv_name_2_0= ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getNameQualifiedNameParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.QualifiedName");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,16,FOLLOW_6); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getOptimisationModelRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            // InternalOptimisationLanguage.g:133:3: ( (lv_problem_4_0= ruleProblemRule ) )?
            int alt2=2;
            int LA2_0 = input.LA(1);

            if ( (LA2_0==18) ) {
                alt2=1;
            }
            switch (alt2) {
                case 1 :
                    // InternalOptimisationLanguage.g:134:4: (lv_problem_4_0= ruleProblemRule )
                    {
                    // InternalOptimisationLanguage.g:134:4: (lv_problem_4_0= ruleProblemRule )
                    // InternalOptimisationLanguage.g:135:5: lv_problem_4_0= ruleProblemRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getProblemProblemRuleParserRuleCall_4_0());
                      				
                    }
                    pushFollow(FOLLOW_7);
                    lv_problem_4_0=ruleProblemRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
                      					}
                      					set(
                      						current,
                      						"problem",
                      						lv_problem_4_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.ProblemRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            // InternalOptimisationLanguage.g:152:3: ( (lv_algorithm_5_0= ruleAlgorithmInstanceRule ) )?
            int alt3=2;
            int LA3_0 = input.LA(1);

            if ( (LA3_0==31) ) {
                alt3=1;
            }
            switch (alt3) {
                case 1 :
                    // InternalOptimisationLanguage.g:153:4: (lv_algorithm_5_0= ruleAlgorithmInstanceRule )
                    {
                    // InternalOptimisationLanguage.g:153:4: (lv_algorithm_5_0= ruleAlgorithmInstanceRule )
                    // InternalOptimisationLanguage.g:154:5: lv_algorithm_5_0= ruleAlgorithmInstanceRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getOptimisationModelRuleAccess().getAlgorithmAlgorithmInstanceRuleParserRuleCall_5_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_algorithm_5_0=ruleAlgorithmInstanceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getOptimisationModelRuleRule());
                      					}
                      					set(
                      						current,
                      						"algorithm",
                      						lv_algorithm_5_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.AlgorithmInstanceRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_6=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_6, grammarAccess.getOptimisationModelRuleAccess().getRightCurlyBracketKeyword_6());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleOptimisationModelRule"


    // $ANTLR start "entryRuleProblemRule"
    // InternalOptimisationLanguage.g:179:1: entryRuleProblemRule returns [EObject current=null] : iv_ruleProblemRule= ruleProblemRule EOF ;
    public final EObject entryRuleProblemRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleProblemRule = null;


        try {
            // InternalOptimisationLanguage.g:179:52: (iv_ruleProblemRule= ruleProblemRule EOF )
            // InternalOptimisationLanguage.g:180:2: iv_ruleProblemRule= ruleProblemRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getProblemRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleProblemRule=ruleProblemRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleProblemRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleProblemRule"


    // $ANTLR start "ruleProblemRule"
    // InternalOptimisationLanguage.g:186:1: ruleProblemRule returns [EObject current=null] : (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )? ( (lv_documentation_18_0= ruleDocumentationRule ) )? otherlv_19= '}' ) ;
    public final EObject ruleProblemRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_3=null;
        Token otherlv_4=null;
        Token otherlv_5=null;
        Token otherlv_7=null;
        Token otherlv_9=null;
        Token otherlv_10=null;
        Token otherlv_12=null;
        Token otherlv_14=null;
        Token otherlv_16=null;
        Token otherlv_19=null;
        AntlrDatatypeRuleToken lv_name_2_0 = null;

        EObject lv_searchSpace_6_0 = null;

        EObject lv_searchSpace_8_0 = null;

        EObject lv_optimisationFunction_11_0 = null;

        EObject lv_optimisationSpace_13_0 = null;

        EObject lv_optimisationSpace_15_0 = null;

        EObject lv_problemData_17_0 = null;

        EObject lv_documentation_18_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:192:2: ( (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )? ( (lv_documentation_18_0= ruleDocumentationRule ) )? otherlv_19= '}' ) )
            // InternalOptimisationLanguage.g:193:2: (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )? ( (lv_documentation_18_0= ruleDocumentationRule ) )? otherlv_19= '}' )
            {
            // InternalOptimisationLanguage.g:193:2: (otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )? ( (lv_documentation_18_0= ruleDocumentationRule ) )? otherlv_19= '}' )
            // InternalOptimisationLanguage.g:194:3: otherlv_0= 'specify' ( ( ruleQualifiedName ) ) ( (lv_name_2_0= ruleStringOrId ) ) otherlv_3= '{' otherlv_4= 'search' otherlv_5= 'for' ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) ) (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )* otherlv_9= 'map' otherlv_10= 'with' ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) ) otherlv_12= 'and' ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) ) (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )* (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )? ( (lv_documentation_18_0= ruleDocumentationRule ) )? otherlv_19= '}'
            {
            otherlv_0=(Token)match(input,18,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getProblemRuleAccess().getSpecifyKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:198:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:199:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:199:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:200:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getProblemRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getDefinitionClassDefinitionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_4);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:217:3: ( (lv_name_2_0= ruleStringOrId ) )
            // InternalOptimisationLanguage.g:218:4: (lv_name_2_0= ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:218:4: (lv_name_2_0= ruleStringOrId )
            // InternalOptimisationLanguage.g:219:5: lv_name_2_0= ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getNameStringOrIdParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_5);
            lv_name_2_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					set(
              						current,
              						"name",
              						lv_name_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.StringOrId");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,16,FOLLOW_9); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getProblemRuleAccess().getLeftCurlyBracketKeyword_3());
              		
            }
            otherlv_4=(Token)match(input,19,FOLLOW_10); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getProblemRuleAccess().getSearchKeyword_4());
              		
            }
            otherlv_5=(Token)match(input,20,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getProblemRuleAccess().getForKeyword_5());
              		
            }
            // InternalOptimisationLanguage.g:248:3: ( (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:249:4: (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:249:4: (lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:250:5: lv_searchSpace_6_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getSearchSpaceTypeDefinitionReferenceRuleParserRuleCall_6_0());
              				
            }
            pushFollow(FOLLOW_12);
            lv_searchSpace_6_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					add(
              						current,
              						"searchSpace",
              						lv_searchSpace_6_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:267:3: (otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) ) )*
            loop4:
            do {
                int alt4=2;
                int LA4_0 = input.LA(1);

                if ( (LA4_0==21) ) {
                    alt4=1;
                }


                switch (alt4) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:268:4: otherlv_7= ',' ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) )
            	    {
            	    otherlv_7=(Token)match(input,21,FOLLOW_11); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_7, grammarAccess.getProblemRuleAccess().getCommaKeyword_7_0());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:272:4: ( (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule ) )
            	    // InternalOptimisationLanguage.g:273:5: (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule )
            	    {
            	    // InternalOptimisationLanguage.g:273:5: (lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule )
            	    // InternalOptimisationLanguage.g:274:6: lv_searchSpace_8_0= ruleTypeDefinitionReferenceRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getProblemRuleAccess().getSearchSpaceTypeDefinitionReferenceRuleParserRuleCall_7_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_12);
            	    lv_searchSpace_8_0=ruleTypeDefinitionReferenceRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getProblemRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"searchSpace",
            	      							lv_searchSpace_8_0,
            	      							"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop4;
                }
            } while (true);

            otherlv_9=(Token)match(input,22,FOLLOW_13); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_9, grammarAccess.getProblemRuleAccess().getMapKeyword_8());
              		
            }
            otherlv_10=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_10, grammarAccess.getProblemRuleAccess().getWithKeyword_9());
              		
            }
            // InternalOptimisationLanguage.g:300:3: ( (lv_optimisationFunction_11_0= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:301:4: (lv_optimisationFunction_11_0= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:301:4: (lv_optimisationFunction_11_0= ruleInstanceLiteralRule )
            // InternalOptimisationLanguage.g:302:5: lv_optimisationFunction_11_0= ruleInstanceLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationFunctionInstanceLiteralRuleParserRuleCall_10_0());
              				
            }
            pushFollow(FOLLOW_14);
            lv_optimisationFunction_11_0=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					set(
              						current,
              						"optimisationFunction",
              						lv_optimisationFunction_11_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.InstanceLiteralRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_12=(Token)match(input,24,FOLLOW_15); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_12, grammarAccess.getProblemRuleAccess().getAndKeyword_11());
              		
            }
            // InternalOptimisationLanguage.g:323:3: ( (lv_optimisationSpace_13_0= ruleOptimisationGoalRule ) )
            // InternalOptimisationLanguage.g:324:4: (lv_optimisationSpace_13_0= ruleOptimisationGoalRule )
            {
            // InternalOptimisationLanguage.g:324:4: (lv_optimisationSpace_13_0= ruleOptimisationGoalRule )
            // InternalOptimisationLanguage.g:325:5: lv_optimisationSpace_13_0= ruleOptimisationGoalRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationSpaceOptimisationGoalRuleParserRuleCall_12_0());
              				
            }
            pushFollow(FOLLOW_16);
            lv_optimisationSpace_13_0=ruleOptimisationGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
              					}
              					add(
              						current,
              						"optimisationSpace",
              						lv_optimisationSpace_13_0,
              						"de.evoal.languages.ol.dsl.OptimisationLanguage.OptimisationGoalRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:342:3: (otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) ) )*
            loop5:
            do {
                int alt5=2;
                int LA5_0 = input.LA(1);

                if ( (LA5_0==21) ) {
                    alt5=1;
                }


                switch (alt5) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:343:4: otherlv_14= ',' ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) )
            	    {
            	    otherlv_14=(Token)match(input,21,FOLLOW_15); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_14, grammarAccess.getProblemRuleAccess().getCommaKeyword_13_0());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:347:4: ( (lv_optimisationSpace_15_0= ruleOptimisationGoalRule ) )
            	    // InternalOptimisationLanguage.g:348:5: (lv_optimisationSpace_15_0= ruleOptimisationGoalRule )
            	    {
            	    // InternalOptimisationLanguage.g:348:5: (lv_optimisationSpace_15_0= ruleOptimisationGoalRule )
            	    // InternalOptimisationLanguage.g:349:6: lv_optimisationSpace_15_0= ruleOptimisationGoalRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getProblemRuleAccess().getOptimisationSpaceOptimisationGoalRuleParserRuleCall_13_1_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_16);
            	    lv_optimisationSpace_15_0=ruleOptimisationGoalRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElementForParent(grammarAccess.getProblemRuleRule());
            	      						}
            	      						add(
            	      							current,
            	      							"optimisationSpace",
            	      							lv_optimisationSpace_15_0,
            	      							"de.evoal.languages.ol.dsl.OptimisationLanguage.OptimisationGoalRule");
            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop5;
                }
            } while (true);

            // InternalOptimisationLanguage.g:367:3: (otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) ) )?
            int alt6=2;
            int LA6_0 = input.LA(1);

            if ( (LA6_0==25) ) {
                alt6=1;
            }
            switch (alt6) {
                case 1 :
                    // InternalOptimisationLanguage.g:368:4: otherlv_16= 'given' ( (lv_problemData_17_0= ruleInstanceLiteralRule ) )
                    {
                    otherlv_16=(Token)match(input,25,FOLLOW_4); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_16, grammarAccess.getProblemRuleAccess().getGivenKeyword_14_0());
                      			
                    }
                    // InternalOptimisationLanguage.g:372:4: ( (lv_problemData_17_0= ruleInstanceLiteralRule ) )
                    // InternalOptimisationLanguage.g:373:5: (lv_problemData_17_0= ruleInstanceLiteralRule )
                    {
                    // InternalOptimisationLanguage.g:373:5: (lv_problemData_17_0= ruleInstanceLiteralRule )
                    // InternalOptimisationLanguage.g:374:6: lv_problemData_17_0= ruleInstanceLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getProblemRuleAccess().getProblemDataInstanceLiteralRuleParserRuleCall_14_1_0());
                      					
                    }
                    pushFollow(FOLLOW_17);
                    lv_problemData_17_0=ruleInstanceLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getProblemRuleRule());
                      						}
                      						set(
                      							current,
                      							"problemData",
                      							lv_problemData_17_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.InstanceLiteralRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }
                    break;

            }

            // InternalOptimisationLanguage.g:392:3: ( (lv_documentation_18_0= ruleDocumentationRule ) )?
            int alt7=2;
            int LA7_0 = input.LA(1);

            if ( (LA7_0==32) ) {
                alt7=1;
            }
            switch (alt7) {
                case 1 :
                    // InternalOptimisationLanguage.g:393:4: (lv_documentation_18_0= ruleDocumentationRule )
                    {
                    // InternalOptimisationLanguage.g:393:4: (lv_documentation_18_0= ruleDocumentationRule )
                    // InternalOptimisationLanguage.g:394:5: lv_documentation_18_0= ruleDocumentationRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getProblemRuleAccess().getDocumentationDocumentationRuleParserRuleCall_15_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_documentation_18_0=ruleDocumentationRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getProblemRuleRule());
                      					}
                      					set(
                      						current,
                      						"documentation",
                      						lv_documentation_18_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.DocumentationRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_19=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_19, grammarAccess.getProblemRuleAccess().getRightCurlyBracketKeyword_16());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleProblemRule"


    // $ANTLR start "entryRuleOptimisationGoalRule"
    // InternalOptimisationLanguage.g:419:1: entryRuleOptimisationGoalRule returns [EObject current=null] : iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF ;
    public final EObject entryRuleOptimisationGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOptimisationGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:419:61: (iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF )
            // InternalOptimisationLanguage.g:420:2: iv_ruleOptimisationGoalRule= ruleOptimisationGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOptimisationGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOptimisationGoalRule=ruleOptimisationGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOptimisationGoalRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleOptimisationGoalRule"


    // $ANTLR start "ruleOptimisationGoalRule"
    // InternalOptimisationLanguage.g:426:1: ruleOptimisationGoalRule returns [EObject current=null] : (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule ) ;
    public final EObject ruleOptimisationGoalRule() throws RecognitionException {
        EObject current = null;

        EObject this_MaximiseGoalRule_0 = null;

        EObject this_MinimiseGoalRule_1 = null;

        EObject this_TargetGoalRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:432:2: ( (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule ) )
            // InternalOptimisationLanguage.g:433:2: (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule )
            {
            // InternalOptimisationLanguage.g:433:2: (this_MaximiseGoalRule_0= ruleMaximiseGoalRule | this_MinimiseGoalRule_1= ruleMinimiseGoalRule | this_TargetGoalRule_2= ruleTargetGoalRule )
            int alt8=3;
            switch ( input.LA(1) ) {
            case 26:
                {
                alt8=1;
                }
                break;
            case 27:
                {
                alt8=2;
                }
                break;
            case 28:
                {
                alt8=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 8, 0, input);

                throw nvae;
            }

            switch (alt8) {
                case 1 :
                    // InternalOptimisationLanguage.g:434:3: this_MaximiseGoalRule_0= ruleMaximiseGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getMaximiseGoalRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_MaximiseGoalRule_0=ruleMaximiseGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_MaximiseGoalRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:446:3: this_MinimiseGoalRule_1= ruleMinimiseGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getMinimiseGoalRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_MinimiseGoalRule_1=ruleMinimiseGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_MinimiseGoalRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:458:3: this_TargetGoalRule_2= ruleTargetGoalRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getOptimisationGoalRuleAccess().getTargetGoalRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TargetGoalRule_2=ruleTargetGoalRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TargetGoalRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleOptimisationGoalRule"


    // $ANTLR start "entryRuleMaximiseGoalRule"
    // InternalOptimisationLanguage.g:473:1: entryRuleMaximiseGoalRule returns [EObject current=null] : iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF ;
    public final EObject entryRuleMaximiseGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMaximiseGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:473:57: (iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF )
            // InternalOptimisationLanguage.g:474:2: iv_ruleMaximiseGoalRule= ruleMaximiseGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMaximiseGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMaximiseGoalRule=ruleMaximiseGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMaximiseGoalRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleMaximiseGoalRule"


    // $ANTLR start "ruleMaximiseGoalRule"
    // InternalOptimisationLanguage.g:480:1: ruleMaximiseGoalRule returns [EObject current=null] : (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) ;
    public final EObject ruleMaximiseGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject lv_data_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:486:2: ( (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) )
            // InternalOptimisationLanguage.g:487:2: (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            {
            // InternalOptimisationLanguage.g:487:2: (otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            // InternalOptimisationLanguage.g:488:3: otherlv_0= 'maximise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            {
            otherlv_0=(Token)match(input,26,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getMaximiseGoalRuleAccess().getMaximiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:492:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:493:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:493:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:494:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getMaximiseGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getMaximiseGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMaximiseGoalRule"


    // $ANTLR start "entryRuleMinimiseGoalRule"
    // InternalOptimisationLanguage.g:515:1: entryRuleMinimiseGoalRule returns [EObject current=null] : iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF ;
    public final EObject entryRuleMinimiseGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMinimiseGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:515:57: (iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF )
            // InternalOptimisationLanguage.g:516:2: iv_ruleMinimiseGoalRule= ruleMinimiseGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMinimiseGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMinimiseGoalRule=ruleMinimiseGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMinimiseGoalRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleMinimiseGoalRule"


    // $ANTLR start "ruleMinimiseGoalRule"
    // InternalOptimisationLanguage.g:522:1: ruleMinimiseGoalRule returns [EObject current=null] : (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) ;
    public final EObject ruleMinimiseGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        EObject lv_data_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:528:2: ( (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) ) )
            // InternalOptimisationLanguage.g:529:2: (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            {
            // InternalOptimisationLanguage.g:529:2: (otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) )
            // InternalOptimisationLanguage.g:530:3: otherlv_0= 'minimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            {
            otherlv_0=(Token)match(input,27,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getMinimiseGoalRuleAccess().getMinimiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:534:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:535:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:535:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:536:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getMinimiseGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getMinimiseGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMinimiseGoalRule"


    // $ANTLR start "entryRuleTargetGoalRule"
    // InternalOptimisationLanguage.g:557:1: entryRuleTargetGoalRule returns [EObject current=null] : iv_ruleTargetGoalRule= ruleTargetGoalRule EOF ;
    public final EObject entryRuleTargetGoalRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTargetGoalRule = null;


        try {
            // InternalOptimisationLanguage.g:557:55: (iv_ruleTargetGoalRule= ruleTargetGoalRule EOF )
            // InternalOptimisationLanguage.g:558:2: iv_ruleTargetGoalRule= ruleTargetGoalRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTargetGoalRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTargetGoalRule=ruleTargetGoalRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTargetGoalRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleTargetGoalRule"


    // $ANTLR start "ruleTargetGoalRule"
    // InternalOptimisationLanguage.g:564:1: ruleTargetGoalRule returns [EObject current=null] : (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) ) ;
    public final EObject ruleTargetGoalRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_2=null;
        Token lv_fromEvaluation_3_0=null;
        Token otherlv_5=null;
        EObject lv_data_1_0 = null;

        EObject lv_value_4_0 = null;

        EObject lv_distance_6_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:570:2: ( (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) ) )
            // InternalOptimisationLanguage.g:571:2: (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) )
            {
            // InternalOptimisationLanguage.g:571:2: (otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) ) )
            // InternalOptimisationLanguage.g:572:3: otherlv_0= 'optimise' ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) ) otherlv_2= 'towards' ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) ) otherlv_5= 'with' ( (lv_distance_6_0= ruleInstanceLiteralRule ) )
            {
            otherlv_0=(Token)match(input,28,FOLLOW_11); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getTargetGoalRuleAccess().getOptimiseKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:576:3: ( (lv_data_1_0= ruleTypeDefinitionReferenceRule ) )
            // InternalOptimisationLanguage.g:577:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            {
            // InternalOptimisationLanguage.g:577:4: (lv_data_1_0= ruleTypeDefinitionReferenceRule )
            // InternalOptimisationLanguage.g:578:5: lv_data_1_0= ruleTypeDefinitionReferenceRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getDataTypeDefinitionReferenceRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_18);
            lv_data_1_0=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
              					}
              					set(
              						current,
              						"data",
              						lv_data_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.TypeDefinitionReferenceRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,29,FOLLOW_19); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getTargetGoalRuleAccess().getTowardsKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:599:3: ( ( (lv_fromEvaluation_3_0= 'target' ) ) | ( (lv_value_4_0= ruleExpressionRule ) ) )
            int alt9=2;
            int LA9_0 = input.LA(1);

            if ( (LA9_0==30) ) {
                alt9=1;
            }
            else if ( ((LA9_0>=RULE_STRING && LA9_0<=RULE_QUOTED_ID)||LA9_0==38||LA9_0==40||LA9_0==42||(LA9_0>=44 && LA9_0<=45)||(LA9_0>=47 && LA9_0<=48)||(LA9_0>=51 && LA9_0<=52)||(LA9_0>=61 && LA9_0<=62)) ) {
                alt9=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 9, 0, input);

                throw nvae;
            }
            switch (alt9) {
                case 1 :
                    // InternalOptimisationLanguage.g:600:4: ( (lv_fromEvaluation_3_0= 'target' ) )
                    {
                    // InternalOptimisationLanguage.g:600:4: ( (lv_fromEvaluation_3_0= 'target' ) )
                    // InternalOptimisationLanguage.g:601:5: (lv_fromEvaluation_3_0= 'target' )
                    {
                    // InternalOptimisationLanguage.g:601:5: (lv_fromEvaluation_3_0= 'target' )
                    // InternalOptimisationLanguage.g:602:6: lv_fromEvaluation_3_0= 'target'
                    {
                    lv_fromEvaluation_3_0=(Token)match(input,30,FOLLOW_13); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						newLeafNode(lv_fromEvaluation_3_0, grammarAccess.getTargetGoalRuleAccess().getFromEvaluationTargetKeyword_3_0_0());
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElement(grammarAccess.getTargetGoalRuleRule());
                      						}
                      						setWithLastConsumed(current, "fromEvaluation", lv_fromEvaluation_3_0 != null, "target");
                      					
                    }

                    }


                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:615:4: ( (lv_value_4_0= ruleExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:615:4: ( (lv_value_4_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:616:5: (lv_value_4_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:616:5: (lv_value_4_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:617:6: lv_value_4_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getValueExpressionRuleParserRuleCall_3_1_0());
                      					
                    }
                    pushFollow(FOLLOW_13);
                    lv_value_4_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
                      						}
                      						set(
                      							current,
                      							"value",
                      							lv_value_4_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }
                    break;

            }

            otherlv_5=(Token)match(input,23,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getTargetGoalRuleAccess().getWithKeyword_4());
              		
            }
            // InternalOptimisationLanguage.g:639:3: ( (lv_distance_6_0= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:640:4: (lv_distance_6_0= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:640:4: (lv_distance_6_0= ruleInstanceLiteralRule )
            // InternalOptimisationLanguage.g:641:5: lv_distance_6_0= ruleInstanceLiteralRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getTargetGoalRuleAccess().getDistanceInstanceLiteralRuleParserRuleCall_5_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_distance_6_0=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getTargetGoalRuleRule());
              					}
              					set(
              						current,
              						"distance",
              						lv_distance_6_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.InstanceLiteralRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleTargetGoalRule"


    // $ANTLR start "entryRuleAlgorithmInstanceRule"
    // InternalOptimisationLanguage.g:662:1: entryRuleAlgorithmInstanceRule returns [EObject current=null] : iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF ;
    public final EObject entryRuleAlgorithmInstanceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAlgorithmInstanceRule = null;


        try {
            // InternalOptimisationLanguage.g:662:62: (iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF )
            // InternalOptimisationLanguage.g:663:2: iv_ruleAlgorithmInstanceRule= ruleAlgorithmInstanceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAlgorithmInstanceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAlgorithmInstanceRule=ruleAlgorithmInstanceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAlgorithmInstanceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAlgorithmInstanceRule"


    // $ANTLR start "ruleAlgorithmInstanceRule"
    // InternalOptimisationLanguage.g:669:1: ruleAlgorithmInstanceRule returns [EObject current=null] : (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' ) ;
    public final EObject ruleAlgorithmInstanceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        Token otherlv_7=null;
        EObject lv_attributes_5_0 = null;

        EObject lv_documentation_6_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:675:2: ( (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' ) )
            // InternalOptimisationLanguage.g:676:2: (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' )
            {
            // InternalOptimisationLanguage.g:676:2: (otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}' )
            // InternalOptimisationLanguage.g:677:3: otherlv_0= 'configure' ( ( ruleQualifiedName ) ) otherlv_2= 'for' ( ( ruleQualifiedName ) ) otherlv_4= '{' ( (lv_attributes_5_0= ruleAttributeRule ) )* ( (lv_documentation_6_0= ruleDocumentationRule ) )? otherlv_7= '}'
            {
            otherlv_0=(Token)match(input,31,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAlgorithmInstanceRuleAccess().getConfigureKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:681:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:682:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:682:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:683:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAlgorithmInstanceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getDefinitionClassDefinitionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_10);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_2=(Token)match(input,20,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getAlgorithmInstanceRuleAccess().getForKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:704:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:705:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:705:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:706:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAlgorithmInstanceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getProblemProblemInstanceCrossReference_3_0());
              				
            }
            pushFollow(FOLLOW_5);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,16,FOLLOW_20); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getAlgorithmInstanceRuleAccess().getLeftCurlyBracketKeyword_4());
              		
            }
            // InternalOptimisationLanguage.g:727:3: ( (lv_attributes_5_0= ruleAttributeRule ) )*
            loop10:
            do {
                int alt10=2;
                int LA10_0 = input.LA(1);

                if ( ((LA10_0>=RULE_ID && LA10_0<=RULE_QUOTED_ID)) ) {
                    alt10=1;
                }


                switch (alt10) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:728:4: (lv_attributes_5_0= ruleAttributeRule )
            	    {
            	    // InternalOptimisationLanguage.g:728:4: (lv_attributes_5_0= ruleAttributeRule )
            	    // InternalOptimisationLanguage.g:729:5: lv_attributes_5_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getAttributesAttributeRuleParserRuleCall_5_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_20);
            	    lv_attributes_5_0=ruleAttributeRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getAlgorithmInstanceRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"attributes",
            	      						lv_attributes_5_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.AttributeRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop10;
                }
            } while (true);

            // InternalOptimisationLanguage.g:746:3: ( (lv_documentation_6_0= ruleDocumentationRule ) )?
            int alt11=2;
            int LA11_0 = input.LA(1);

            if ( (LA11_0==32) ) {
                alt11=1;
            }
            switch (alt11) {
                case 1 :
                    // InternalOptimisationLanguage.g:747:4: (lv_documentation_6_0= ruleDocumentationRule )
                    {
                    // InternalOptimisationLanguage.g:747:4: (lv_documentation_6_0= ruleDocumentationRule )
                    // InternalOptimisationLanguage.g:748:5: lv_documentation_6_0= ruleDocumentationRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getAlgorithmInstanceRuleAccess().getDocumentationDocumentationRuleParserRuleCall_6_0());
                      				
                    }
                    pushFollow(FOLLOW_8);
                    lv_documentation_6_0=ruleDocumentationRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getAlgorithmInstanceRuleRule());
                      					}
                      					set(
                      						current,
                      						"documentation",
                      						lv_documentation_6_0,
                      						"de.evoal.languages.ol.dsl.OptimisationLanguage.DocumentationRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }

            otherlv_7=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_7, grammarAccess.getAlgorithmInstanceRuleAccess().getRightCurlyBracketKeyword_7());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAlgorithmInstanceRule"


    // $ANTLR start "entryRuleDocumentationRule"
    // InternalOptimisationLanguage.g:773:1: entryRuleDocumentationRule returns [EObject current=null] : iv_ruleDocumentationRule= ruleDocumentationRule EOF ;
    public final EObject entryRuleDocumentationRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleDocumentationRule = null;


        try {
            // InternalOptimisationLanguage.g:773:58: (iv_ruleDocumentationRule= ruleDocumentationRule EOF )
            // InternalOptimisationLanguage.g:774:2: iv_ruleDocumentationRule= ruleDocumentationRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getDocumentationRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleDocumentationRule=ruleDocumentationRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleDocumentationRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleDocumentationRule"


    // $ANTLR start "ruleDocumentationRule"
    // InternalOptimisationLanguage.g:780:1: ruleDocumentationRule returns [EObject current=null] : (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' ) ;
    public final EObject ruleDocumentationRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject this_ArrayRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:786:2: ( (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' ) )
            // InternalOptimisationLanguage.g:787:2: (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' )
            {
            // InternalOptimisationLanguage.g:787:2: (otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';' )
            // InternalOptimisationLanguage.g:788:3: otherlv_0= 'document' otherlv_1= ':=' this_ArrayRule_2= ruleArrayRule otherlv_3= ';'
            {
            otherlv_0=(Token)match(input,32,FOLLOW_21); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getDocumentationRuleAccess().getDocumentKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,33,FOLLOW_22); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getDocumentationRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getDocumentationRuleAccess().getArrayRuleParserRuleCall_2());
              		
            }
            pushFollow(FOLLOW_23);
            this_ArrayRule_2=ruleArrayRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_ArrayRule_2;
              			afterParserOrEnumRuleCall();
              		
            }
            otherlv_3=(Token)match(input,34,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getDocumentationRuleAccess().getSemicolonKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleDocumentationRule"


    // $ANTLR start "entryRuleExpressionRule"
    // InternalOptimisationLanguage.g:815:1: entryRuleExpressionRule returns [EObject current=null] : iv_ruleExpressionRule= ruleExpressionRule EOF ;
    public final EObject entryRuleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:815:55: (iv_ruleExpressionRule= ruleExpressionRule EOF )
            // InternalOptimisationLanguage.g:816:2: iv_ruleExpressionRule= ruleExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleExpressionRule=ruleExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleExpressionRule"


    // $ANTLR start "ruleExpressionRule"
    // InternalOptimisationLanguage.g:822:1: ruleExpressionRule returns [EObject current=null] : this_OrExpressionRule_0= ruleOrExpressionRule ;
    public final EObject ruleExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_OrExpressionRule_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:828:2: (this_OrExpressionRule_0= ruleOrExpressionRule )
            // InternalOptimisationLanguage.g:829:2: this_OrExpressionRule_0= ruleOrExpressionRule
            {
            if ( state.backtracking==0 ) {

              		/* */
              	
            }
            if ( state.backtracking==0 ) {

              		newCompositeNode(grammarAccess.getExpressionRuleAccess().getOrExpressionRuleParserRuleCall());
              	
            }
            pushFollow(FOLLOW_2);
            this_OrExpressionRule_0=ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              		current = this_OrExpressionRule_0;
              		afterParserOrEnumRuleCall();
              	
            }

            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleExpressionRule"


    // $ANTLR start "entryRuleOrExpressionRule"
    // InternalOptimisationLanguage.g:843:1: entryRuleOrExpressionRule returns [EObject current=null] : iv_ruleOrExpressionRule= ruleOrExpressionRule EOF ;
    public final EObject entryRuleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleOrExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:843:57: (iv_ruleOrExpressionRule= ruleOrExpressionRule EOF )
            // InternalOptimisationLanguage.g:844:2: iv_ruleOrExpressionRule= ruleOrExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getOrExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleOrExpressionRule=ruleOrExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleOrExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleOrExpressionRule"


    // $ANTLR start "ruleOrExpressionRule"
    // InternalOptimisationLanguage.g:850:1: ruleOrExpressionRule returns [EObject current=null] : (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) ;
    public final EObject ruleOrExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_XorExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:856:2: ( (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:857:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:857:2: (this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:858:3: this_XorExpressionRule_0= ruleXorExpressionRule ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getXorExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_24);
            this_XorExpressionRule_0=ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_XorExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:869:3: ( () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+ )?
            int alt13=2;
            int LA13_0 = input.LA(1);

            if ( (LA13_0==35) ) {
                alt13=1;
            }
            switch (alt13) {
                case 1 :
                    // InternalOptimisationLanguage.g:870:4: () (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:870:4: ()
                    // InternalOptimisationLanguage.g:871:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getOrExpressionRuleAccess().getOrExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:880:4: (otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) ) )+
                    int cnt12=0;
                    loop12:
                    do {
                        int alt12=2;
                        int LA12_0 = input.LA(1);

                        if ( (LA12_0==35) ) {
                            alt12=1;
                        }


                        switch (alt12) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:881:5: otherlv_2= 'OR' ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,35,FOLLOW_19); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getOrExpressionRuleAccess().getORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:885:5: ( (lv_subExpressions_3_0= ruleXorExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:886:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:886:6: (lv_subExpressions_3_0= ruleXorExpressionRule )
                    	    // InternalOptimisationLanguage.g:887:7: lv_subExpressions_3_0= ruleXorExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getOrExpressionRuleAccess().getSubExpressionsXorExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_24);
                    	    lv_subExpressions_3_0=ruleXorExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getOrExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.XorExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt12 >= 1 ) break loop12;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(12, input);
                                throw eee;
                        }
                        cnt12++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleOrExpressionRule"


    // $ANTLR start "entryRuleXorExpressionRule"
    // InternalOptimisationLanguage.g:910:1: entryRuleXorExpressionRule returns [EObject current=null] : iv_ruleXorExpressionRule= ruleXorExpressionRule EOF ;
    public final EObject entryRuleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleXorExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:910:58: (iv_ruleXorExpressionRule= ruleXorExpressionRule EOF )
            // InternalOptimisationLanguage.g:911:2: iv_ruleXorExpressionRule= ruleXorExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getXorExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleXorExpressionRule=ruleXorExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleXorExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleXorExpressionRule"


    // $ANTLR start "ruleXorExpressionRule"
    // InternalOptimisationLanguage.g:917:1: ruleXorExpressionRule returns [EObject current=null] : (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) ;
    public final EObject ruleXorExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_AndExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:923:2: ( (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:924:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:924:2: (this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:925:3: this_AndExpressionRule_0= ruleAndExpressionRule ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getAndExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_25);
            this_AndExpressionRule_0=ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AndExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:936:3: ( () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+ )?
            int alt15=2;
            int LA15_0 = input.LA(1);

            if ( (LA15_0==36) ) {
                alt15=1;
            }
            switch (alt15) {
                case 1 :
                    // InternalOptimisationLanguage.g:937:4: () (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:937:4: ()
                    // InternalOptimisationLanguage.g:938:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getXorExpressionRuleAccess().getXorExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:947:4: (otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) ) )+
                    int cnt14=0;
                    loop14:
                    do {
                        int alt14=2;
                        int LA14_0 = input.LA(1);

                        if ( (LA14_0==36) ) {
                            alt14=1;
                        }


                        switch (alt14) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:948:5: otherlv_2= 'XOR' ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,36,FOLLOW_19); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getXorExpressionRuleAccess().getXORKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:952:5: ( (lv_subExpressions_3_0= ruleAndExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:953:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:953:6: (lv_subExpressions_3_0= ruleAndExpressionRule )
                    	    // InternalOptimisationLanguage.g:954:7: lv_subExpressions_3_0= ruleAndExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getXorExpressionRuleAccess().getSubExpressionsAndExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_25);
                    	    lv_subExpressions_3_0=ruleAndExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getXorExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.AndExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt14 >= 1 ) break loop14;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(14, input);
                                throw eee;
                        }
                        cnt14++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleXorExpressionRule"


    // $ANTLR start "entryRuleAndExpressionRule"
    // InternalOptimisationLanguage.g:977:1: entryRuleAndExpressionRule returns [EObject current=null] : iv_ruleAndExpressionRule= ruleAndExpressionRule EOF ;
    public final EObject entryRuleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAndExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:977:58: (iv_ruleAndExpressionRule= ruleAndExpressionRule EOF )
            // InternalOptimisationLanguage.g:978:2: iv_ruleAndExpressionRule= ruleAndExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAndExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAndExpressionRule=ruleAndExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAndExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAndExpressionRule"


    // $ANTLR start "ruleAndExpressionRule"
    // InternalOptimisationLanguage.g:984:1: ruleAndExpressionRule returns [EObject current=null] : (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAndExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_NotExpressionRule_0 = null;

        EObject lv_subExpressions_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:990:2: ( (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:991:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:991:2: (this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:992:3: this_NotExpressionRule_0= ruleNotExpressionRule ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getNotExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_26);
            this_NotExpressionRule_0=ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_NotExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:1003:3: ( () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+ )?
            int alt17=2;
            int LA17_0 = input.LA(1);

            if ( (LA17_0==37) ) {
                alt17=1;
            }
            switch (alt17) {
                case 1 :
                    // InternalOptimisationLanguage.g:1004:4: () (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:1004:4: ()
                    // InternalOptimisationLanguage.g:1005:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndAdd(
                      						grammarAccess.getAndExpressionRuleAccess().getAndExpressionSubExpressionsAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:1014:4: (otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) ) )+
                    int cnt16=0;
                    loop16:
                    do {
                        int alt16=2;
                        int LA16_0 = input.LA(1);

                        if ( (LA16_0==37) ) {
                            alt16=1;
                        }


                        switch (alt16) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1015:5: otherlv_2= 'AND' ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    {
                    	    otherlv_2=(Token)match(input,37,FOLLOW_19); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_2, grammarAccess.getAndExpressionRuleAccess().getANDKeyword_1_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:1019:5: ( (lv_subExpressions_3_0= ruleNotExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1020:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1020:6: (lv_subExpressions_3_0= ruleNotExpressionRule )
                    	    // InternalOptimisationLanguage.g:1021:7: lv_subExpressions_3_0= ruleNotExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAndExpressionRuleAccess().getSubExpressionsNotExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_26);
                    	    lv_subExpressions_3_0=ruleNotExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAndExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"subExpressions",
                    	      								lv_subExpressions_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.NotExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt16 >= 1 ) break loop16;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(16, input);
                                throw eee;
                        }
                        cnt16++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAndExpressionRule"


    // $ANTLR start "entryRuleNotExpressionRule"
    // InternalOptimisationLanguage.g:1044:1: entryRuleNotExpressionRule returns [EObject current=null] : iv_ruleNotExpressionRule= ruleNotExpressionRule EOF ;
    public final EObject entryRuleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNotExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1044:58: (iv_ruleNotExpressionRule= ruleNotExpressionRule EOF )
            // InternalOptimisationLanguage.g:1045:2: iv_ruleNotExpressionRule= ruleNotExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getNotExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleNotExpressionRule=ruleNotExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleNotExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleNotExpressionRule"


    // $ANTLR start "ruleNotExpressionRule"
    // InternalOptimisationLanguage.g:1051:1: ruleNotExpressionRule returns [EObject current=null] : (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) ;
    public final EObject ruleNotExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_ComparisonExpressionRule_0 = null;

        EObject lv_operand_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1057:2: ( (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) ) )
            // InternalOptimisationLanguage.g:1058:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            {
            // InternalOptimisationLanguage.g:1058:2: (this_ComparisonExpressionRule_0= ruleComparisonExpressionRule | ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) ) )
            int alt18=2;
            int LA18_0 = input.LA(1);

            if ( ((LA18_0>=RULE_STRING && LA18_0<=RULE_QUOTED_ID)||LA18_0==40||LA18_0==42||(LA18_0>=44 && LA18_0<=45)||(LA18_0>=47 && LA18_0<=48)||(LA18_0>=51 && LA18_0<=52)||(LA18_0>=61 && LA18_0<=62)) ) {
                alt18=1;
            }
            else if ( (LA18_0==38) ) {
                alt18=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 18, 0, input);

                throw nvae;
            }
            switch (alt18) {
                case 1 :
                    // InternalOptimisationLanguage.g:1059:3: this_ComparisonExpressionRule_0= ruleComparisonExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNotExpressionRuleAccess().getComparisonExpressionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ComparisonExpressionRule_0=ruleComparisonExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ComparisonExpressionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:1071:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    {
                    // InternalOptimisationLanguage.g:1071:3: ( () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) ) )
                    // InternalOptimisationLanguage.g:1072:4: () otherlv_2= '!' ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1072:4: ()
                    // InternalOptimisationLanguage.g:1073:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElement(
                      						grammarAccess.getNotExpressionRuleAccess().getNotExpressionAction_1_0(),
                      						current);
                      				
                    }

                    }

                    otherlv_2=(Token)match(input,38,FOLLOW_27); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getNotExpressionRuleAccess().getExclamationMarkKeyword_1_1());
                      			
                    }
                    // InternalOptimisationLanguage.g:1086:4: ( (lv_operand_3_0= ruleComparisonExpressionRule ) )
                    // InternalOptimisationLanguage.g:1087:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1087:5: (lv_operand_3_0= ruleComparisonExpressionRule )
                    // InternalOptimisationLanguage.g:1088:6: lv_operand_3_0= ruleComparisonExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getNotExpressionRuleAccess().getOperandComparisonExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_operand_3_0=ruleComparisonExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getNotExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"operand",
                      							lv_operand_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ComparisonExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleNotExpressionRule"


    // $ANTLR start "entryRuleComparisonExpressionRule"
    // InternalOptimisationLanguage.g:1110:1: entryRuleComparisonExpressionRule returns [EObject current=null] : iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF ;
    public final EObject entryRuleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleComparisonExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1110:65: (iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF )
            // InternalOptimisationLanguage.g:1111:2: iv_ruleComparisonExpressionRule= ruleComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleComparisonExpressionRule=ruleComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleComparisonExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleComparisonExpressionRule"


    // $ANTLR start "ruleComparisonExpressionRule"
    // InternalOptimisationLanguage.g:1117:1: ruleComparisonExpressionRule returns [EObject current=null] : (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) ;
    public final EObject ruleComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_AddOrSubtractExpressionRule_0 = null;

        EObject lv_comparison_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1123:2: ( (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? ) )
            // InternalOptimisationLanguage.g:1124:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1124:2: (this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )? )
            // InternalOptimisationLanguage.g:1125:3: this_AddOrSubtractExpressionRule_0= ruleAddOrSubtractExpressionRule ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_28);
            this_AddOrSubtractExpressionRule_0=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_AddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:1136:3: ( () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+ )?
            int alt20=2;
            int LA20_0 = input.LA(1);

            if ( ((LA20_0>=55 && LA20_0<=60)) ) {
                alt20=1;
            }
            switch (alt20) {
                case 1 :
                    // InternalOptimisationLanguage.g:1137:4: () ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    {
                    // InternalOptimisationLanguage.g:1137:4: ()
                    // InternalOptimisationLanguage.g:1138:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getComparisonExpressionRuleAccess().getComparisonExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:1147:4: ( (lv_comparison_2_0= rulePartialComparisonExpressionRule ) )+
                    int cnt19=0;
                    loop19:
                    do {
                        int alt19=2;
                        int LA19_0 = input.LA(1);

                        if ( ((LA19_0>=55 && LA19_0<=60)) ) {
                            alt19=1;
                        }


                        switch (alt19) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1148:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1148:5: (lv_comparison_2_0= rulePartialComparisonExpressionRule )
                    	    // InternalOptimisationLanguage.g:1149:6: lv_comparison_2_0= rulePartialComparisonExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getComparisonExpressionRuleAccess().getComparisonPartialComparisonExpressionRuleParserRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_28);
                    	    lv_comparison_2_0=rulePartialComparisonExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getComparisonExpressionRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"comparison",
                    	      							lv_comparison_2_0,
                    	      							"de.evoal.languages.base.dsl.BaseLanguage.PartialComparisonExpressionRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt19 >= 1 ) break loop19;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(19, input);
                                throw eee;
                        }
                        cnt19++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleComparisonExpressionRule"


    // $ANTLR start "entryRulePartialComparisonExpressionRule"
    // InternalOptimisationLanguage.g:1171:1: entryRulePartialComparisonExpressionRule returns [EObject current=null] : iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF ;
    public final EObject entryRulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePartialComparisonExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1171:72: (iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF )
            // InternalOptimisationLanguage.g:1172:2: iv_rulePartialComparisonExpressionRule= rulePartialComparisonExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePartialComparisonExpressionRule=rulePartialComparisonExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePartialComparisonExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePartialComparisonExpressionRule"


    // $ANTLR start "rulePartialComparisonExpressionRule"
    // InternalOptimisationLanguage.g:1178:1: rulePartialComparisonExpressionRule returns [EObject current=null] : ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) ;
    public final EObject rulePartialComparisonExpressionRule() throws RecognitionException {
        EObject current = null;

        Enumerator lv_operator_0_0 = null;

        EObject lv_subExpression_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1184:2: ( ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) ) )
            // InternalOptimisationLanguage.g:1185:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            {
            // InternalOptimisationLanguage.g:1185:2: ( ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) ) )
            // InternalOptimisationLanguage.g:1186:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) ) ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            {
            // InternalOptimisationLanguage.g:1186:3: ( (lv_operator_0_0= ruleComparisonOperatorRule ) )
            // InternalOptimisationLanguage.g:1187:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            {
            // InternalOptimisationLanguage.g:1187:4: (lv_operator_0_0= ruleComparisonOperatorRule )
            // InternalOptimisationLanguage.g:1188:5: lv_operator_0_0= ruleComparisonOperatorRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleAccess().getOperatorComparisonOperatorRuleEnumRuleCall_0_0());
              				
            }
            pushFollow(FOLLOW_27);
            lv_operator_0_0=ruleComparisonOperatorRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getPartialComparisonExpressionRuleRule());
              					}
              					set(
              						current,
              						"operator",
              						lv_operator_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ComparisonOperatorRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:1205:3: ( (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule ) )
            // InternalOptimisationLanguage.g:1206:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            {
            // InternalOptimisationLanguage.g:1206:4: (lv_subExpression_1_0= ruleAddOrSubtractExpressionRule )
            // InternalOptimisationLanguage.g:1207:5: lv_subExpression_1_0= ruleAddOrSubtractExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getPartialComparisonExpressionRuleAccess().getSubExpressionAddOrSubtractExpressionRuleParserRuleCall_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            lv_subExpression_1_0=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getPartialComparisonExpressionRuleRule());
              					}
              					set(
              						current,
              						"subExpression",
              						lv_subExpression_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractExpressionRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePartialComparisonExpressionRule"


    // $ANTLR start "entryRuleAddOrSubtractExpressionRule"
    // InternalOptimisationLanguage.g:1228:1: entryRuleAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAddOrSubtractExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1228:68: (iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF )
            // InternalOptimisationLanguage.g:1229:2: iv_ruleAddOrSubtractExpressionRule= ruleAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAddOrSubtractExpressionRule=ruleAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAddOrSubtractExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAddOrSubtractExpressionRule"


    // $ANTLR start "ruleAddOrSubtractExpressionRule"
    // InternalOptimisationLanguage.g:1235:1: ruleAddOrSubtractExpressionRule returns [EObject current=null] : (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) ;
    public final EObject ruleAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_MultiplyDivideModuloExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1241:2: ( (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:1242:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1242:2: (this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:1243:3: this_MultiplyDivideModuloExpressionRule_0= ruleMultiplyDivideModuloExpressionRule ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getMultiplyDivideModuloExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_29);
            this_MultiplyDivideModuloExpressionRule_0=ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_MultiplyDivideModuloExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:1254:3: ( () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+ )?
            int alt22=2;
            int LA22_0 = input.LA(1);

            if ( ((LA22_0>=61 && LA22_0<=62)) ) {
                alt22=1;
            }
            switch (alt22) {
                case 1 :
                    // InternalOptimisationLanguage.g:1255:4: () ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:1255:4: ()
                    // InternalOptimisationLanguage.g:1256:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getAddOrSubtractExpressionRuleAccess().getAddOrSubtractExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:1265:4: ( ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) ) )+
                    int cnt21=0;
                    loop21:
                    do {
                        int alt21=2;
                        int LA21_0 = input.LA(1);

                        if ( ((LA21_0>=61 && LA21_0<=62)) ) {
                            alt21=1;
                        }


                        switch (alt21) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1266:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) ) ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    {
                    	    // InternalOptimisationLanguage.g:1266:5: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )
                    	    // InternalOptimisationLanguage.g:1267:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1267:6: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalOptimisationLanguage.g:1268:7: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_27);
                    	    lv_operators_2_0=ruleAddOrSubtractOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAddOrSubtractExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operators",
                    	      								lv_operators_2_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractOperatorRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }

                    	    // InternalOptimisationLanguage.g:1285:5: ( (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1286:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1286:6: (lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule )
                    	    // InternalOptimisationLanguage.g:1287:7: lv_operands_3_0= ruleMultiplyDivideModuloExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getAddOrSubtractExpressionRuleAccess().getOperandsMultiplyDivideModuloExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_29);
                    	    lv_operands_3_0=ruleMultiplyDivideModuloExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getAddOrSubtractExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operands",
                    	      								lv_operands_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.MultiplyDivideModuloExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt21 >= 1 ) break loop21;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(21, input);
                                throw eee;
                        }
                        cnt21++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAddOrSubtractExpressionRule"


    // $ANTLR start "entryRuleMultiplyDivideModuloExpressionRule"
    // InternalOptimisationLanguage.g:1310:1: entryRuleMultiplyDivideModuloExpressionRule returns [EObject current=null] : iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF ;
    public final EObject entryRuleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleMultiplyDivideModuloExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1310:75: (iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF )
            // InternalOptimisationLanguage.g:1311:2: iv_ruleMultiplyDivideModuloExpressionRule= ruleMultiplyDivideModuloExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleMultiplyDivideModuloExpressionRule=ruleMultiplyDivideModuloExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleMultiplyDivideModuloExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "ruleMultiplyDivideModuloExpressionRule"
    // InternalOptimisationLanguage.g:1317:1: ruleMultiplyDivideModuloExpressionRule returns [EObject current=null] : (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) ;
    public final EObject ruleMultiplyDivideModuloExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PowerOfExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_operands_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1323:2: ( (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? ) )
            // InternalOptimisationLanguage.g:1324:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            {
            // InternalOptimisationLanguage.g:1324:2: (this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )? )
            // InternalOptimisationLanguage.g:1325:3: this_PowerOfExpressionRule_0= rulePowerOfExpressionRule ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getPowerOfExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_30);
            this_PowerOfExpressionRule_0=rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_PowerOfExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:1336:3: ( () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+ )?
            int alt24=2;
            int LA24_0 = input.LA(1);

            if ( ((LA24_0>=63 && LA24_0<=65)) ) {
                alt24=1;
            }
            switch (alt24) {
                case 1 :
                    // InternalOptimisationLanguage.g:1337:4: () ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    {
                    // InternalOptimisationLanguage.g:1337:4: ()
                    // InternalOptimisationLanguage.g:1338:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getMultiplyDivideModuloExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:1347:4: ( ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) ) )+
                    int cnt23=0;
                    loop23:
                    do {
                        int alt23=2;
                        int LA23_0 = input.LA(1);

                        if ( ((LA23_0>=63 && LA23_0<=65)) ) {
                            alt23=1;
                        }


                        switch (alt23) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1348:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) ) ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    {
                    	    // InternalOptimisationLanguage.g:1348:5: ( (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule ) )
                    	    // InternalOptimisationLanguage.g:1349:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1349:6: (lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule )
                    	    // InternalOptimisationLanguage.g:1350:7: lv_operators_2_0= ruleMultiplyDivideModuloOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperatorsMultiplyDivideModuloOperatorRuleEnumRuleCall_1_1_0_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_27);
                    	    lv_operators_2_0=ruleMultiplyDivideModuloOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getMultiplyDivideModuloExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operators",
                    	      								lv_operators_2_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.MultiplyDivideModuloOperatorRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }

                    	    // InternalOptimisationLanguage.g:1367:5: ( (lv_operands_3_0= rulePowerOfExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1368:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1368:6: (lv_operands_3_0= rulePowerOfExpressionRule )
                    	    // InternalOptimisationLanguage.g:1369:7: lv_operands_3_0= rulePowerOfExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getMultiplyDivideModuloExpressionRuleAccess().getOperandsPowerOfExpressionRuleParserRuleCall_1_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_30);
                    	    lv_operands_3_0=rulePowerOfExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getMultiplyDivideModuloExpressionRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"operands",
                    	      								lv_operands_3_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.PowerOfExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt23 >= 1 ) break loop23;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(23, input);
                                throw eee;
                        }
                        cnt23++;
                    } while (true);


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMultiplyDivideModuloExpressionRule"


    // $ANTLR start "entryRulePowerOfExpressionRule"
    // InternalOptimisationLanguage.g:1392:1: entryRulePowerOfExpressionRule returns [EObject current=null] : iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF ;
    public final EObject entryRulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePowerOfExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1392:62: (iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF )
            // InternalOptimisationLanguage.g:1393:2: iv_rulePowerOfExpressionRule= rulePowerOfExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPowerOfExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePowerOfExpressionRule=rulePowerOfExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePowerOfExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePowerOfExpressionRule"


    // $ANTLR start "rulePowerOfExpressionRule"
    // InternalOptimisationLanguage.g:1399:1: rulePowerOfExpressionRule returns [EObject current=null] : (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) ;
    public final EObject rulePowerOfExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_2=null;
        EObject this_UnaryAddOrSubtractExpressionRule_0 = null;

        EObject lv_rightOperand_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1405:2: ( (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? ) )
            // InternalOptimisationLanguage.g:1406:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            {
            // InternalOptimisationLanguage.g:1406:2: (this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )? )
            // InternalOptimisationLanguage.g:1407:3: this_UnaryAddOrSubtractExpressionRule_0= ruleUnaryAddOrSubtractExpressionRule ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            {
            if ( state.backtracking==0 ) {

              			/* */
              		
            }
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getPowerOfExpressionRuleAccess().getUnaryAddOrSubtractExpressionRuleParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_31);
            this_UnaryAddOrSubtractExpressionRule_0=ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current = this_UnaryAddOrSubtractExpressionRule_0;
              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:1418:3: ( () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) ) )?
            int alt25=2;
            int LA25_0 = input.LA(1);

            if ( (LA25_0==39) ) {
                alt25=1;
            }
            switch (alt25) {
                case 1 :
                    // InternalOptimisationLanguage.g:1419:4: () otherlv_2= '^' ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1419:4: ()
                    // InternalOptimisationLanguage.g:1420:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElementAndSet(
                      						grammarAccess.getPowerOfExpressionRuleAccess().getPowerOfExpressionLeftOperandAction_1_0(),
                      						current);
                      				
                    }

                    }

                    otherlv_2=(Token)match(input,39,FOLLOW_27); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getPowerOfExpressionRuleAccess().getCircumflexAccentKeyword_1_1());
                      			
                    }
                    // InternalOptimisationLanguage.g:1433:4: ( (lv_rightOperand_3_0= rulePowerOfExpressionRule ) )
                    // InternalOptimisationLanguage.g:1434:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1434:5: (lv_rightOperand_3_0= rulePowerOfExpressionRule )
                    // InternalOptimisationLanguage.g:1435:6: lv_rightOperand_3_0= rulePowerOfExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getPowerOfExpressionRuleAccess().getRightOperandPowerOfExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_rightOperand_3_0=rulePowerOfExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getPowerOfExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"rightOperand",
                      							lv_rightOperand_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.PowerOfExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePowerOfExpressionRule"


    // $ANTLR start "entryRuleUnaryAddOrSubtractExpressionRule"
    // InternalOptimisationLanguage.g:1457:1: entryRuleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF ;
    public final EObject entryRuleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleUnaryAddOrSubtractExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1457:73: (iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF )
            // InternalOptimisationLanguage.g:1458:2: iv_ruleUnaryAddOrSubtractExpressionRule= ruleUnaryAddOrSubtractExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleUnaryAddOrSubtractExpressionRule=ruleUnaryAddOrSubtractExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleUnaryAddOrSubtractExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "ruleUnaryAddOrSubtractExpressionRule"
    // InternalOptimisationLanguage.g:1464:1: ruleUnaryAddOrSubtractExpressionRule returns [EObject current=null] : (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) ;
    public final EObject ruleUnaryAddOrSubtractExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject this_PrimaryExpressionRule_0 = null;

        Enumerator lv_operators_2_0 = null;

        EObject lv_subExpression_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1470:2: ( (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) ) )
            // InternalOptimisationLanguage.g:1471:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            {
            // InternalOptimisationLanguage.g:1471:2: (this_PrimaryExpressionRule_0= rulePrimaryExpressionRule | ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) ) )
            int alt27=2;
            int LA27_0 = input.LA(1);

            if ( ((LA27_0>=RULE_STRING && LA27_0<=RULE_QUOTED_ID)||LA27_0==40||LA27_0==42||(LA27_0>=44 && LA27_0<=45)||(LA27_0>=47 && LA27_0<=48)||(LA27_0>=51 && LA27_0<=52)) ) {
                alt27=1;
            }
            else if ( ((LA27_0>=61 && LA27_0<=62)) ) {
                alt27=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 27, 0, input);

                throw nvae;
            }
            switch (alt27) {
                case 1 :
                    // InternalOptimisationLanguage.g:1472:3: this_PrimaryExpressionRule_0= rulePrimaryExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getPrimaryExpressionRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_PrimaryExpressionRule_0=rulePrimaryExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_PrimaryExpressionRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:1484:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    {
                    // InternalOptimisationLanguage.g:1484:3: ( () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) ) )
                    // InternalOptimisationLanguage.g:1485:4: () ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+ ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    {
                    // InternalOptimisationLanguage.g:1485:4: ()
                    // InternalOptimisationLanguage.g:1486:5: 
                    {
                    if ( state.backtracking==0 ) {

                      					/* */
                      				
                    }
                    if ( state.backtracking==0 ) {

                      					current = forceCreateModelElement(
                      						grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getUnaryAddOrSubtractExpressionAction_1_0(),
                      						current);
                      				
                    }

                    }

                    // InternalOptimisationLanguage.g:1495:4: ( (lv_operators_2_0= ruleAddOrSubtractOperatorRule ) )+
                    int cnt26=0;
                    loop26:
                    do {
                        int alt26=2;
                        int LA26_0 = input.LA(1);

                        if ( ((LA26_0>=61 && LA26_0<=62)) ) {
                            alt26=1;
                        }


                        switch (alt26) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1496:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1496:5: (lv_operators_2_0= ruleAddOrSubtractOperatorRule )
                    	    // InternalOptimisationLanguage.g:1497:6: lv_operators_2_0= ruleAddOrSubtractOperatorRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      						newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getOperatorsAddOrSubtractOperatorRuleEnumRuleCall_1_1_0());
                    	      					
                    	    }
                    	    pushFollow(FOLLOW_27);
                    	    lv_operators_2_0=ruleAddOrSubtractOperatorRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      						if (current==null) {
                    	      							current = createModelElementForParent(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule());
                    	      						}
                    	      						add(
                    	      							current,
                    	      							"operators",
                    	      							lv_operators_2_0,
                    	      							"de.evoal.languages.base.dsl.BaseLanguage.AddOrSubtractOperatorRule");
                    	      						afterParserOrEnumRuleCall();
                    	      					
                    	    }

                    	    }


                    	    }
                    	    break;

                    	default :
                    	    if ( cnt26 >= 1 ) break loop26;
                    	    if (state.backtracking>0) {state.failed=true; return current;}
                                EarlyExitException eee =
                                    new EarlyExitException(26, input);
                                throw eee;
                        }
                        cnt26++;
                    } while (true);

                    // InternalOptimisationLanguage.g:1514:4: ( (lv_subExpression_3_0= rulePrimaryExpressionRule ) )
                    // InternalOptimisationLanguage.g:1515:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1515:5: (lv_subExpression_3_0= rulePrimaryExpressionRule )
                    // InternalOptimisationLanguage.g:1516:6: lv_subExpression_3_0= rulePrimaryExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getUnaryAddOrSubtractExpressionRuleAccess().getSubExpressionPrimaryExpressionRuleParserRuleCall_1_2_0());
                      					
                    }
                    pushFollow(FOLLOW_2);
                    lv_subExpression_3_0=rulePrimaryExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getUnaryAddOrSubtractExpressionRuleRule());
                      						}
                      						set(
                      							current,
                      							"subExpression",
                      							lv_subExpression_3_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.PrimaryExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }


                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleUnaryAddOrSubtractExpressionRule"


    // $ANTLR start "entryRulePrimaryExpressionRule"
    // InternalOptimisationLanguage.g:1538:1: entryRulePrimaryExpressionRule returns [EObject current=null] : iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF ;
    public final EObject entryRulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePrimaryExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1538:62: (iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF )
            // InternalOptimisationLanguage.g:1539:2: iv_rulePrimaryExpressionRule= rulePrimaryExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPrimaryExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePrimaryExpressionRule=rulePrimaryExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePrimaryExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePrimaryExpressionRule"


    // $ANTLR start "rulePrimaryExpressionRule"
    // InternalOptimisationLanguage.g:1545:1: rulePrimaryExpressionRule returns [EObject current=null] : (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) ;
    public final EObject rulePrimaryExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject this_ArrayRule_0 = null;

        EObject this_CallRule_1 = null;

        EObject this_LiteralRule_2 = null;

        EObject this_ExpressionRule_4 = null;

        EObject this_PathExpressionRule_6 = null;

        EObject this_ReferenceRule_7 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1551:2: ( (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule ) )
            // InternalOptimisationLanguage.g:1552:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            {
            // InternalOptimisationLanguage.g:1552:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )
            int alt28=6;
            alt28 = dfa28.predict(input);
            switch (alt28) {
                case 1 :
                    // InternalOptimisationLanguage.g:1553:3: this_ArrayRule_0= ruleArrayRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getArrayRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ArrayRule_0=ruleArrayRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ArrayRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:1565:3: this_CallRule_1= ruleCallRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getCallRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_CallRule_1=ruleCallRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_CallRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:1577:3: this_LiteralRule_2= ruleLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getLiteralRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_LiteralRule_2=ruleLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_LiteralRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalOptimisationLanguage.g:1589:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    {
                    // InternalOptimisationLanguage.g:1589:3: (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' )
                    // InternalOptimisationLanguage.g:1590:4: otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')'
                    {
                    otherlv_3=(Token)match(input,40,FOLLOW_19); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_3, grammarAccess.getPrimaryExpressionRuleAccess().getLeftParenthesisKeyword_3_0());
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				/* */
                      			
                    }
                    if ( state.backtracking==0 ) {

                      				newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getExpressionRuleParserRuleCall_3_1());
                      			
                    }
                    pushFollow(FOLLOW_32);
                    this_ExpressionRule_4=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = this_ExpressionRule_4;
                      				afterParserOrEnumRuleCall();
                      			
                    }
                    otherlv_5=(Token)match(input,41,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_5, grammarAccess.getPrimaryExpressionRuleAccess().getRightParenthesisKeyword_3_2());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalOptimisationLanguage.g:1611:3: this_PathExpressionRule_6= rulePathExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getPathExpressionRuleParserRuleCall_4());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_PathExpressionRule_6=rulePathExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_PathExpressionRule_6;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 6 :
                    // InternalOptimisationLanguage.g:1623:3: this_ReferenceRule_7= ruleReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getPrimaryExpressionRuleAccess().getReferenceRuleParserRuleCall_5());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ReferenceRule_7=ruleReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ReferenceRule_7;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePrimaryExpressionRule"


    // $ANTLR start "entryRuleArrayRule"
    // InternalOptimisationLanguage.g:1638:1: entryRuleArrayRule returns [EObject current=null] : iv_ruleArrayRule= ruleArrayRule EOF ;
    public final EObject entryRuleArrayRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleArrayRule = null;


        try {
            // InternalOptimisationLanguage.g:1638:50: (iv_ruleArrayRule= ruleArrayRule EOF )
            // InternalOptimisationLanguage.g:1639:2: iv_ruleArrayRule= ruleArrayRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getArrayRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleArrayRule=ruleArrayRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleArrayRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleArrayRule"


    // $ANTLR start "ruleArrayRule"
    // InternalOptimisationLanguage.g:1645:1: ruleArrayRule returns [EObject current=null] : ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) ;
    public final EObject ruleArrayRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_values_2_0 = null;

        EObject lv_values_4_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1651:2: ( ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' ) )
            // InternalOptimisationLanguage.g:1652:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            {
            // InternalOptimisationLanguage.g:1652:2: ( () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']' )
            // InternalOptimisationLanguage.g:1653:3: () otherlv_1= '[' ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ']'
            {
            // InternalOptimisationLanguage.g:1653:3: ()
            // InternalOptimisationLanguage.g:1654:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getArrayRuleAccess().getArrayExpressionAction_0(),
              					current);
              			
            }

            }

            otherlv_1=(Token)match(input,42,FOLLOW_33); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getArrayRuleAccess().getLeftSquareBracketKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1667:3: ( ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )* )?
            int alt30=2;
            int LA30_0 = input.LA(1);

            if ( ((LA30_0>=RULE_STRING && LA30_0<=RULE_QUOTED_ID)||LA30_0==38||LA30_0==40||LA30_0==42||(LA30_0>=44 && LA30_0<=45)||(LA30_0>=47 && LA30_0<=48)||(LA30_0>=51 && LA30_0<=52)||(LA30_0>=61 && LA30_0<=62)) ) {
                alt30=1;
            }
            switch (alt30) {
                case 1 :
                    // InternalOptimisationLanguage.g:1668:4: ( (lv_values_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalOptimisationLanguage.g:1668:4: ( (lv_values_2_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:1669:5: (lv_values_2_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1669:5: (lv_values_2_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:1670:6: lv_values_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_34);
                    lv_values_2_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getArrayRuleRule());
                      						}
                      						add(
                      							current,
                      							"values",
                      							lv_values_2_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }

                    // InternalOptimisationLanguage.g:1687:4: (otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) ) )*
                    loop29:
                    do {
                        int alt29=2;
                        int LA29_0 = input.LA(1);

                        if ( (LA29_0==21) ) {
                            alt29=1;
                        }


                        switch (alt29) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1688:5: otherlv_3= ',' ( (lv_values_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,21,FOLLOW_19); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getArrayRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:1692:5: ( (lv_values_4_0= ruleExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1693:6: (lv_values_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1693:6: (lv_values_4_0= ruleExpressionRule )
                    	    // InternalOptimisationLanguage.g:1694:7: lv_values_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getArrayRuleAccess().getValuesExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_34);
                    	    lv_values_4_0=ruleExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getArrayRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"values",
                    	      								lv_values_4_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop29;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_5=(Token)match(input,43,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getArrayRuleAccess().getRightSquareBracketKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleArrayRule"


    // $ANTLR start "entryRulePathExpressionRule"
    // InternalOptimisationLanguage.g:1721:1: entryRulePathExpressionRule returns [EObject current=null] : iv_rulePathExpressionRule= rulePathExpressionRule EOF ;
    public final EObject entryRulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        EObject iv_rulePathExpressionRule = null;


        try {
            // InternalOptimisationLanguage.g:1721:59: (iv_rulePathExpressionRule= rulePathExpressionRule EOF )
            // InternalOptimisationLanguage.g:1722:2: iv_rulePathExpressionRule= rulePathExpressionRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getPathExpressionRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_rulePathExpressionRule=rulePathExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_rulePathExpressionRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRulePathExpressionRule"


    // $ANTLR start "rulePathExpressionRule"
    // InternalOptimisationLanguage.g:1728:1: rulePathExpressionRule returns [EObject current=null] : (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) ;
    public final EObject rulePathExpressionRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_path_1_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1734:2: ( (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) ) )
            // InternalOptimisationLanguage.g:1735:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            {
            // InternalOptimisationLanguage.g:1735:2: (otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) ) )
            // InternalOptimisationLanguage.g:1736:3: otherlv_0= 'path' ( (lv_path_1_0= RULE_STRING ) )
            {
            otherlv_0=(Token)match(input,44,FOLLOW_35); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getPathExpressionRuleAccess().getPathKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:1740:3: ( (lv_path_1_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:1741:4: (lv_path_1_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:1741:4: (lv_path_1_0= RULE_STRING )
            // InternalOptimisationLanguage.g:1742:5: lv_path_1_0= RULE_STRING
            {
            lv_path_1_0=(Token)match(input,RULE_STRING,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_path_1_0, grammarAccess.getPathExpressionRuleAccess().getPathSTRINGTerminalRuleCall_1_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getPathExpressionRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"path",
              						lv_path_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "rulePathExpressionRule"


    // $ANTLR start "entryRuleCallRule"
    // InternalOptimisationLanguage.g:1762:1: entryRuleCallRule returns [EObject current=null] : iv_ruleCallRule= ruleCallRule EOF ;
    public final EObject entryRuleCallRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleCallRule = null;


        try {
            // InternalOptimisationLanguage.g:1762:49: (iv_ruleCallRule= ruleCallRule EOF )
            // InternalOptimisationLanguage.g:1763:2: iv_ruleCallRule= ruleCallRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getCallRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleCallRule=ruleCallRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleCallRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleCallRule"


    // $ANTLR start "ruleCallRule"
    // InternalOptimisationLanguage.g:1769:1: ruleCallRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) ;
    public final EObject ruleCallRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        Token otherlv_5=null;
        EObject lv_parameters_2_0 = null;

        EObject lv_parameters_4_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1775:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' ) )
            // InternalOptimisationLanguage.g:1776:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            {
            // InternalOptimisationLanguage.g:1776:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')' )
            // InternalOptimisationLanguage.g:1777:3: ( ( ruleQualifiedName ) ) otherlv_1= '(' ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )? otherlv_5= ')'
            {
            // InternalOptimisationLanguage.g:1777:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:1778:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:1778:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:1779:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getCallRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getCallRuleAccess().getFunctionFunctionDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_36);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,40,FOLLOW_37); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getCallRuleAccess().getLeftParenthesisKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1800:3: ( ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )* )?
            int alt32=2;
            int LA32_0 = input.LA(1);

            if ( ((LA32_0>=RULE_STRING && LA32_0<=RULE_QUOTED_ID)||LA32_0==38||LA32_0==40||LA32_0==42||(LA32_0>=44 && LA32_0<=45)||(LA32_0>=47 && LA32_0<=48)||(LA32_0>=51 && LA32_0<=52)||(LA32_0>=61 && LA32_0<=62)) ) {
                alt32=1;
            }
            switch (alt32) {
                case 1 :
                    // InternalOptimisationLanguage.g:1801:4: ( (lv_parameters_2_0= ruleExpressionRule ) ) (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    {
                    // InternalOptimisationLanguage.g:1801:4: ( (lv_parameters_2_0= ruleExpressionRule ) )
                    // InternalOptimisationLanguage.g:1802:5: (lv_parameters_2_0= ruleExpressionRule )
                    {
                    // InternalOptimisationLanguage.g:1802:5: (lv_parameters_2_0= ruleExpressionRule )
                    // InternalOptimisationLanguage.g:1803:6: lv_parameters_2_0= ruleExpressionRule
                    {
                    if ( state.backtracking==0 ) {

                      						newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_0_0());
                      					
                    }
                    pushFollow(FOLLOW_38);
                    lv_parameters_2_0=ruleExpressionRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElementForParent(grammarAccess.getCallRuleRule());
                      						}
                      						add(
                      							current,
                      							"parameters",
                      							lv_parameters_2_0,
                      							"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                      						afterParserOrEnumRuleCall();
                      					
                    }

                    }


                    }

                    // InternalOptimisationLanguage.g:1820:4: (otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) ) )*
                    loop31:
                    do {
                        int alt31=2;
                        int LA31_0 = input.LA(1);

                        if ( (LA31_0==21) ) {
                            alt31=1;
                        }


                        switch (alt31) {
                    	case 1 :
                    	    // InternalOptimisationLanguage.g:1821:5: otherlv_3= ',' ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    {
                    	    otherlv_3=(Token)match(input,21,FOLLOW_19); if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      					newLeafNode(otherlv_3, grammarAccess.getCallRuleAccess().getCommaKeyword_2_1_0());
                    	      				
                    	    }
                    	    // InternalOptimisationLanguage.g:1825:5: ( (lv_parameters_4_0= ruleExpressionRule ) )
                    	    // InternalOptimisationLanguage.g:1826:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    {
                    	    // InternalOptimisationLanguage.g:1826:6: (lv_parameters_4_0= ruleExpressionRule )
                    	    // InternalOptimisationLanguage.g:1827:7: lv_parameters_4_0= ruleExpressionRule
                    	    {
                    	    if ( state.backtracking==0 ) {

                    	      							newCompositeNode(grammarAccess.getCallRuleAccess().getParametersExpressionRuleParserRuleCall_2_1_1_0());
                    	      						
                    	    }
                    	    pushFollow(FOLLOW_38);
                    	    lv_parameters_4_0=ruleExpressionRule();

                    	    state._fsp--;
                    	    if (state.failed) return current;
                    	    if ( state.backtracking==0 ) {

                    	      							if (current==null) {
                    	      								current = createModelElementForParent(grammarAccess.getCallRuleRule());
                    	      							}
                    	      							add(
                    	      								current,
                    	      								"parameters",
                    	      								lv_parameters_4_0,
                    	      								"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
                    	      							afterParserOrEnumRuleCall();
                    	      						
                    	    }

                    	    }


                    	    }


                    	    }
                    	    break;

                    	default :
                    	    break loop31;
                        }
                    } while (true);


                    }
                    break;

            }

            otherlv_5=(Token)match(input,41,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_5, grammarAccess.getCallRuleAccess().getRightParenthesisKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleCallRule"


    // $ANTLR start "entryRuleReferenceRule"
    // InternalOptimisationLanguage.g:1854:1: entryRuleReferenceRule returns [EObject current=null] : iv_ruleReferenceRule= ruleReferenceRule EOF ;
    public final EObject entryRuleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1854:54: (iv_ruleReferenceRule= ruleReferenceRule EOF )
            // InternalOptimisationLanguage.g:1855:2: iv_ruleReferenceRule= ruleReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleReferenceRule=ruleReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleReferenceRule"


    // $ANTLR start "ruleReferenceRule"
    // InternalOptimisationLanguage.g:1861:1: ruleReferenceRule returns [EObject current=null] : (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) ;
    public final EObject ruleReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_ValueDefinitionReferenceRule_0 = null;

        EObject this_TypeDefinitionReferenceRule_1 = null;

        EObject this_AttributeReferenceRule_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1867:2: ( (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule ) )
            // InternalOptimisationLanguage.g:1868:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            {
            // InternalOptimisationLanguage.g:1868:2: (this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule | this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule | this_AttributeReferenceRule_2= ruleAttributeReferenceRule )
            int alt33=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt33=1;
                }
                break;
            case 47:
            case 48:
                {
                alt33=2;
                }
                break;
            case 45:
                {
                alt33=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 33, 0, input);

                throw nvae;
            }

            switch (alt33) {
                case 1 :
                    // InternalOptimisationLanguage.g:1869:3: this_ValueDefinitionReferenceRule_0= ruleValueDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getValueDefinitionReferenceRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_ValueDefinitionReferenceRule_0=ruleValueDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_ValueDefinitionReferenceRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:1881:3: this_TypeDefinitionReferenceRule_1= ruleTypeDefinitionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getTypeDefinitionReferenceRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_TypeDefinitionReferenceRule_1=ruleTypeDefinitionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_TypeDefinitionReferenceRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:1893:3: this_AttributeReferenceRule_2= ruleAttributeReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getReferenceRuleAccess().getAttributeReferenceRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_AttributeReferenceRule_2=ruleAttributeReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_AttributeReferenceRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleReferenceRule"


    // $ANTLR start "entryRuleAttributeReferenceRule"
    // InternalOptimisationLanguage.g:1908:1: entryRuleAttributeReferenceRule returns [EObject current=null] : iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF ;
    public final EObject entryRuleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1908:63: (iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF )
            // InternalOptimisationLanguage.g:1909:2: iv_ruleAttributeReferenceRule= ruleAttributeReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAttributeReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAttributeReferenceRule=ruleAttributeReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAttributeReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAttributeReferenceRule"


    // $ANTLR start "ruleAttributeReferenceRule"
    // InternalOptimisationLanguage.g:1915:1: ruleAttributeReferenceRule returns [EObject current=null] : (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) ;
    public final EObject ruleAttributeReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token otherlv_1=null;
        Token otherlv_4=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:1921:2: ( (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* ) )
            // InternalOptimisationLanguage.g:1922:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            {
            // InternalOptimisationLanguage.g:1922:2: (otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )* )
            // InternalOptimisationLanguage.g:1923:3: otherlv_0= 'self' otherlv_1= '.' ( ( ruleStringOrId ) ) ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            {
            otherlv_0=(Token)match(input,45,FOLLOW_39); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getAttributeReferenceRuleAccess().getSelfKeyword_0());
              		
            }
            otherlv_1=(Token)match(input,46,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:1931:3: ( ( ruleStringOrId ) )
            // InternalOptimisationLanguage.g:1932:4: ( ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:1932:4: ( ruleStringOrId )
            // InternalOptimisationLanguage.g:1933:5: ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAttributeReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_2_0());
              				
            }
            pushFollow(FOLLOW_40);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:1950:3: ( () otherlv_4= '.' ( ( ruleStringOrId ) ) )*
            loop34:
            do {
                int alt34=2;
                int LA34_0 = input.LA(1);

                if ( (LA34_0==46) ) {
                    alt34=1;
                }


                switch (alt34) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:1951:4: () otherlv_4= '.' ( ( ruleStringOrId ) )
            	    {
            	    // InternalOptimisationLanguage.g:1951:4: ()
            	    // InternalOptimisationLanguage.g:1952:5: 
            	    {
            	    if ( state.backtracking==0 ) {

            	      					/* */
            	      				
            	    }
            	    if ( state.backtracking==0 ) {

            	      					current = forceCreateModelElementAndSet(
            	      						grammarAccess.getAttributeReferenceRuleAccess().getAttributeReferenceTargetAction_3_0(),
            	      						current);
            	      				
            	    }

            	    }

            	    otherlv_4=(Token)match(input,46,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				newLeafNode(otherlv_4, grammarAccess.getAttributeReferenceRuleAccess().getFullStopKeyword_3_1());
            	      			
            	    }
            	    // InternalOptimisationLanguage.g:1965:4: ( ( ruleStringOrId ) )
            	    // InternalOptimisationLanguage.g:1966:5: ( ruleStringOrId )
            	    {
            	    // InternalOptimisationLanguage.g:1966:5: ( ruleStringOrId )
            	    // InternalOptimisationLanguage.g:1967:6: ruleStringOrId
            	    {
            	    if ( state.backtracking==0 ) {

            	      						/* */
            	      					
            	    }
            	    if ( state.backtracking==0 ) {

            	      						if (current==null) {
            	      							current = createModelElement(grammarAccess.getAttributeReferenceRuleRule());
            	      						}
            	      					
            	    }
            	    if ( state.backtracking==0 ) {

            	      						newCompositeNode(grammarAccess.getAttributeReferenceRuleAccess().getAttributeAttributeDefinitionCrossReference_3_2_0());
            	      					
            	    }
            	    pushFollow(FOLLOW_40);
            	    ruleStringOrId();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      						afterParserOrEnumRuleCall();
            	      					
            	    }

            	    }


            	    }


            	    }
            	    break;

            	default :
            	    break loop34;
                }
            } while (true);


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAttributeReferenceRule"


    // $ANTLR start "entryRuleValueDefinitionReferenceRule"
    // InternalOptimisationLanguage.g:1989:1: entryRuleValueDefinitionReferenceRule returns [EObject current=null] : iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF ;
    public final EObject entryRuleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleValueDefinitionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:1989:69: (iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF )
            // InternalOptimisationLanguage.g:1990:2: iv_ruleValueDefinitionReferenceRule= ruleValueDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getValueDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleValueDefinitionReferenceRule=ruleValueDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleValueDefinitionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleValueDefinitionReferenceRule"


    // $ANTLR start "ruleValueDefinitionReferenceRule"
    // InternalOptimisationLanguage.g:1996:1: ruleValueDefinitionReferenceRule returns [EObject current=null] : ( ( ruleQualifiedName ) ) ;
    public final EObject ruleValueDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2002:2: ( ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:2003:2: ( ( ruleQualifiedName ) )
            {
            // InternalOptimisationLanguage.g:2003:2: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2004:3: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2004:3: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2005:4: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				if (current==null) {
              					current = createModelElement(grammarAccess.getValueDefinitionReferenceRuleRule());
              				}
              			
            }
            if ( state.backtracking==0 ) {

              				newCompositeNode(grammarAccess.getValueDefinitionReferenceRuleAccess().getDefinitionValueDefinitionCrossReference_0());
              			
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              				afterParserOrEnumRuleCall();
              			
            }

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleValueDefinitionReferenceRule"


    // $ANTLR start "entryRuleTypeDefinitionReferenceRule"
    // InternalOptimisationLanguage.g:2025:1: entryRuleTypeDefinitionReferenceRule returns [EObject current=null] : iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF ;
    public final EObject entryRuleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleTypeDefinitionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2025:68: (iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF )
            // InternalOptimisationLanguage.g:2026:2: iv_ruleTypeDefinitionReferenceRule= ruleTypeDefinitionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleTypeDefinitionReferenceRule=ruleTypeDefinitionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleTypeDefinitionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleTypeDefinitionReferenceRule"


    // $ANTLR start "ruleTypeDefinitionReferenceRule"
    // InternalOptimisationLanguage.g:2032:1: ruleTypeDefinitionReferenceRule returns [EObject current=null] : (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) ;
    public final EObject ruleTypeDefinitionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject this_BaseDataReferenceRule_0 = null;

        EObject this_StructuredDataDescriptionReferenceRule_1 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2038:2: ( (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule ) )
            // InternalOptimisationLanguage.g:2039:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            {
            // InternalOptimisationLanguage.g:2039:2: (this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule | this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule )
            int alt35=2;
            int LA35_0 = input.LA(1);

            if ( (LA35_0==47) ) {
                alt35=1;
            }
            else if ( (LA35_0==48) ) {
                alt35=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 35, 0, input);

                throw nvae;
            }
            switch (alt35) {
                case 1 :
                    // InternalOptimisationLanguage.g:2040:3: this_BaseDataReferenceRule_0= ruleBaseDataReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleAccess().getBaseDataReferenceRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BaseDataReferenceRule_0=ruleBaseDataReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BaseDataReferenceRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2052:3: this_StructuredDataDescriptionReferenceRule_1= ruleStructuredDataDescriptionReferenceRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getTypeDefinitionReferenceRuleAccess().getStructuredDataDescriptionReferenceRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StructuredDataDescriptionReferenceRule_1=ruleStructuredDataDescriptionReferenceRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StructuredDataDescriptionReferenceRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleTypeDefinitionReferenceRule"


    // $ANTLR start "entryRuleBaseDataReferenceRule"
    // InternalOptimisationLanguage.g:2067:1: entryRuleBaseDataReferenceRule returns [EObject current=null] : iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF ;
    public final EObject entryRuleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBaseDataReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2067:62: (iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF )
            // InternalOptimisationLanguage.g:2068:2: iv_ruleBaseDataReferenceRule= ruleBaseDataReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBaseDataReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBaseDataReferenceRule=ruleBaseDataReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBaseDataReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleBaseDataReferenceRule"


    // $ANTLR start "ruleBaseDataReferenceRule"
    // InternalOptimisationLanguage.g:2074:1: ruleBaseDataReferenceRule returns [EObject current=null] : (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleBaseDataReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2080:2: ( (otherlv_0= 'data' ( ( ruleQualifiedName ) ) ) )
            // InternalOptimisationLanguage.g:2081:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            {
            // InternalOptimisationLanguage.g:2081:2: (otherlv_0= 'data' ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:2082:3: otherlv_0= 'data' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,47,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getBaseDataReferenceRuleAccess().getDataKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2086:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2087:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2087:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2088:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getBaseDataReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getBaseDataReferenceRuleAccess().getDefinitionBaseDataDescriptionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleBaseDataReferenceRule"


    // $ANTLR start "entryRuleStructuredDataDescriptionReferenceRule"
    // InternalOptimisationLanguage.g:2109:1: entryRuleStructuredDataDescriptionReferenceRule returns [EObject current=null] : iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF ;
    public final EObject entryRuleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStructuredDataDescriptionReferenceRule = null;


        try {
            // InternalOptimisationLanguage.g:2109:79: (iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF )
            // InternalOptimisationLanguage.g:2110:2: iv_ruleStructuredDataDescriptionReferenceRule= ruleStructuredDataDescriptionReferenceRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStructuredDataDescriptionReferenceRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStructuredDataDescriptionReferenceRule=ruleStructuredDataDescriptionReferenceRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStructuredDataDescriptionReferenceRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "ruleStructuredDataDescriptionReferenceRule"
    // InternalOptimisationLanguage.g:2116:1: ruleStructuredDataDescriptionReferenceRule returns [EObject current=null] : (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) ;
    public final EObject ruleStructuredDataDescriptionReferenceRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2122:2: ( (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) ) )
            // InternalOptimisationLanguage.g:2123:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            {
            // InternalOptimisationLanguage.g:2123:2: (otherlv_0= 'instance' ( ( ruleQualifiedName ) ) )
            // InternalOptimisationLanguage.g:2124:3: otherlv_0= 'instance' ( ( ruleQualifiedName ) )
            {
            otherlv_0=(Token)match(input,48,FOLLOW_4); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getInstanceKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2128:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2129:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2129:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2130:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getStructuredDataDescriptionReferenceRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getStructuredDataDescriptionReferenceRuleAccess().getDefinitionStructuredDataDescriptionCrossReference_1_0());
              				
            }
            pushFollow(FOLLOW_2);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStructuredDataDescriptionReferenceRule"


    // $ANTLR start "entryRuleLiteralRule"
    // InternalOptimisationLanguage.g:2151:1: entryRuleLiteralRule returns [EObject current=null] : iv_ruleLiteralRule= ruleLiteralRule EOF ;
    public final EObject entryRuleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2151:52: (iv_ruleLiteralRule= ruleLiteralRule EOF )
            // InternalOptimisationLanguage.g:2152:2: iv_ruleLiteralRule= ruleLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleLiteralRule=ruleLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleLiteralRule"


    // $ANTLR start "ruleLiteralRule"
    // InternalOptimisationLanguage.g:2158:1: ruleLiteralRule returns [EObject current=null] : (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) ;
    public final EObject ruleLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_NumberLiteralRule_0 = null;

        EObject this_StringLiteralRule_1 = null;

        EObject this_BooleanLiteralRule_2 = null;

        EObject this_InstanceLiteralRule_3 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2164:2: ( (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule ) )
            // InternalOptimisationLanguage.g:2165:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            {
            // InternalOptimisationLanguage.g:2165:2: (this_NumberLiteralRule_0= ruleNumberLiteralRule | this_StringLiteralRule_1= ruleStringLiteralRule | this_BooleanLiteralRule_2= ruleBooleanLiteralRule | this_InstanceLiteralRule_3= ruleInstanceLiteralRule )
            int alt36=4;
            switch ( input.LA(1) ) {
            case RULE_DOUBLE:
            case RULE_INT:
                {
                alt36=1;
                }
                break;
            case RULE_STRING:
                {
                alt36=2;
                }
                break;
            case 51:
            case 52:
                {
                alt36=3;
                }
                break;
            case RULE_ID:
            case RULE_QUOTED_ID:
                {
                alt36=4;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 36, 0, input);

                throw nvae;
            }

            switch (alt36) {
                case 1 :
                    // InternalOptimisationLanguage.g:2166:3: this_NumberLiteralRule_0= ruleNumberLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getNumberLiteralRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_NumberLiteralRule_0=ruleNumberLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_NumberLiteralRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2178:3: this_StringLiteralRule_1= ruleStringLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getStringLiteralRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_StringLiteralRule_1=ruleStringLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_StringLiteralRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2190:3: this_BooleanLiteralRule_2= ruleBooleanLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getBooleanLiteralRuleParserRuleCall_2());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_BooleanLiteralRule_2=ruleBooleanLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_BooleanLiteralRule_2;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 4 :
                    // InternalOptimisationLanguage.g:2202:3: this_InstanceLiteralRule_3= ruleInstanceLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getLiteralRuleAccess().getInstanceLiteralRuleParserRuleCall_3());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_InstanceLiteralRule_3=ruleInstanceLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_InstanceLiteralRule_3;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleLiteralRule"


    // $ANTLR start "entryRuleInstanceLiteralRule"
    // InternalOptimisationLanguage.g:2217:1: entryRuleInstanceLiteralRule returns [EObject current=null] : iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF ;
    public final EObject entryRuleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleInstanceLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2217:60: (iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF )
            // InternalOptimisationLanguage.g:2218:2: iv_ruleInstanceLiteralRule= ruleInstanceLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getInstanceLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleInstanceLiteralRule=ruleInstanceLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleInstanceLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleInstanceLiteralRule"


    // $ANTLR start "ruleInstanceLiteralRule"
    // InternalOptimisationLanguage.g:2224:1: ruleInstanceLiteralRule returns [EObject current=null] : ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) ;
    public final EObject ruleInstanceLiteralRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_attributes_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2230:2: ( ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' ) )
            // InternalOptimisationLanguage.g:2231:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            {
            // InternalOptimisationLanguage.g:2231:2: ( ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}' )
            // InternalOptimisationLanguage.g:2232:3: ( ( ruleQualifiedName ) ) otherlv_1= '{' ( (lv_attributes_2_0= ruleAttributeRule ) )* otherlv_3= '}'
            {
            // InternalOptimisationLanguage.g:2232:3: ( ( ruleQualifiedName ) )
            // InternalOptimisationLanguage.g:2233:4: ( ruleQualifiedName )
            {
            // InternalOptimisationLanguage.g:2233:4: ( ruleQualifiedName )
            // InternalOptimisationLanguage.g:2234:5: ruleQualifiedName
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getInstanceLiteralRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getDefinitionClassDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_5);
            ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,16,FOLLOW_41); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getInstanceLiteralRuleAccess().getLeftCurlyBracketKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:2255:3: ( (lv_attributes_2_0= ruleAttributeRule ) )*
            loop37:
            do {
                int alt37=2;
                int LA37_0 = input.LA(1);

                if ( ((LA37_0>=RULE_ID && LA37_0<=RULE_QUOTED_ID)) ) {
                    alt37=1;
                }


                switch (alt37) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:2256:4: (lv_attributes_2_0= ruleAttributeRule )
            	    {
            	    // InternalOptimisationLanguage.g:2256:4: (lv_attributes_2_0= ruleAttributeRule )
            	    // InternalOptimisationLanguage.g:2257:5: lv_attributes_2_0= ruleAttributeRule
            	    {
            	    if ( state.backtracking==0 ) {

            	      					newCompositeNode(grammarAccess.getInstanceLiteralRuleAccess().getAttributesAttributeRuleParserRuleCall_2_0());
            	      				
            	    }
            	    pushFollow(FOLLOW_41);
            	    lv_attributes_2_0=ruleAttributeRule();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      					if (current==null) {
            	      						current = createModelElementForParent(grammarAccess.getInstanceLiteralRuleRule());
            	      					}
            	      					add(
            	      						current,
            	      						"attributes",
            	      						lv_attributes_2_0,
            	      						"de.evoal.languages.base.dsl.BaseLanguage.AttributeRule");
            	      					afterParserOrEnumRuleCall();
            	      				
            	    }

            	    }


            	    }
            	    break;

            	default :
            	    break loop37;
                }
            } while (true);

            otherlv_3=(Token)match(input,17,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getInstanceLiteralRuleAccess().getRightCurlyBracketKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleInstanceLiteralRule"


    // $ANTLR start "entryRuleAttributeRule"
    // InternalOptimisationLanguage.g:2282:1: entryRuleAttributeRule returns [EObject current=null] : iv_ruleAttributeRule= ruleAttributeRule EOF ;
    public final EObject entryRuleAttributeRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleAttributeRule = null;


        try {
            // InternalOptimisationLanguage.g:2282:54: (iv_ruleAttributeRule= ruleAttributeRule EOF )
            // InternalOptimisationLanguage.g:2283:2: iv_ruleAttributeRule= ruleAttributeRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getAttributeRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleAttributeRule=ruleAttributeRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleAttributeRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleAttributeRule"


    // $ANTLR start "ruleAttributeRule"
    // InternalOptimisationLanguage.g:2289:1: ruleAttributeRule returns [EObject current=null] : ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) ;
    public final EObject ruleAttributeRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_1=null;
        Token otherlv_3=null;
        EObject lv_value_2_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2295:2: ( ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' ) )
            // InternalOptimisationLanguage.g:2296:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            {
            // InternalOptimisationLanguage.g:2296:2: ( ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';' )
            // InternalOptimisationLanguage.g:2297:3: ( ( ruleStringOrId ) ) otherlv_1= ':=' ( (lv_value_2_0= ruleExpressionRule ) ) otherlv_3= ';'
            {
            // InternalOptimisationLanguage.g:2297:3: ( ( ruleStringOrId ) )
            // InternalOptimisationLanguage.g:2298:4: ( ruleStringOrId )
            {
            // InternalOptimisationLanguage.g:2298:4: ( ruleStringOrId )
            // InternalOptimisationLanguage.g:2299:5: ruleStringOrId
            {
            if ( state.backtracking==0 ) {

              					/* */
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getAttributeRuleRule());
              					}
              				
            }
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getDefinitionAttributeDefinitionCrossReference_0_0());
              				
            }
            pushFollow(FOLLOW_21);
            ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_1=(Token)match(input,33,FOLLOW_19); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_1, grammarAccess.getAttributeRuleAccess().getColonEqualsSignKeyword_1());
              		
            }
            // InternalOptimisationLanguage.g:2320:3: ( (lv_value_2_0= ruleExpressionRule ) )
            // InternalOptimisationLanguage.g:2321:4: (lv_value_2_0= ruleExpressionRule )
            {
            // InternalOptimisationLanguage.g:2321:4: (lv_value_2_0= ruleExpressionRule )
            // InternalOptimisationLanguage.g:2322:5: lv_value_2_0= ruleExpressionRule
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getAttributeRuleAccess().getValueExpressionRuleParserRuleCall_2_0());
              				
            }
            pushFollow(FOLLOW_23);
            lv_value_2_0=ruleExpressionRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getAttributeRuleRule());
              					}
              					set(
              						current,
              						"value",
              						lv_value_2_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ExpressionRule");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_3=(Token)match(input,34,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_3, grammarAccess.getAttributeRuleAccess().getSemicolonKeyword_3());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAttributeRule"


    // $ANTLR start "entryRuleNumberLiteralRule"
    // InternalOptimisationLanguage.g:2347:1: entryRuleNumberLiteralRule returns [EObject current=null] : iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF ;
    public final EObject entryRuleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleNumberLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2347:58: (iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF )
            // InternalOptimisationLanguage.g:2348:2: iv_ruleNumberLiteralRule= ruleNumberLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getNumberLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleNumberLiteralRule=ruleNumberLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleNumberLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleNumberLiteralRule"


    // $ANTLR start "ruleNumberLiteralRule"
    // InternalOptimisationLanguage.g:2354:1: ruleNumberLiteralRule returns [EObject current=null] : (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) ;
    public final EObject ruleNumberLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject this_RealLiteralRule_0 = null;

        EObject this_IntegerLiteralRule_1 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2360:2: ( (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule ) )
            // InternalOptimisationLanguage.g:2361:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            {
            // InternalOptimisationLanguage.g:2361:2: (this_RealLiteralRule_0= ruleRealLiteralRule | this_IntegerLiteralRule_1= ruleIntegerLiteralRule )
            int alt38=2;
            int LA38_0 = input.LA(1);

            if ( (LA38_0==RULE_DOUBLE) ) {
                alt38=1;
            }
            else if ( (LA38_0==RULE_INT) ) {
                alt38=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 38, 0, input);

                throw nvae;
            }
            switch (alt38) {
                case 1 :
                    // InternalOptimisationLanguage.g:2362:3: this_RealLiteralRule_0= ruleRealLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNumberLiteralRuleAccess().getRealLiteralRuleParserRuleCall_0());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_RealLiteralRule_0=ruleRealLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_RealLiteralRule_0;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2374:3: this_IntegerLiteralRule_1= ruleIntegerLiteralRule
                    {
                    if ( state.backtracking==0 ) {

                      			/* */
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newCompositeNode(grammarAccess.getNumberLiteralRuleAccess().getIntegerLiteralRuleParserRuleCall_1());
                      		
                    }
                    pushFollow(FOLLOW_2);
                    this_IntegerLiteralRule_1=ruleIntegerLiteralRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current = this_IntegerLiteralRule_1;
                      			afterParserOrEnumRuleCall();
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleNumberLiteralRule"


    // $ANTLR start "entryRuleRealLiteralRule"
    // InternalOptimisationLanguage.g:2389:1: entryRuleRealLiteralRule returns [EObject current=null] : iv_ruleRealLiteralRule= ruleRealLiteralRule EOF ;
    public final EObject entryRuleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleRealLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2389:56: (iv_ruleRealLiteralRule= ruleRealLiteralRule EOF )
            // InternalOptimisationLanguage.g:2390:2: iv_ruleRealLiteralRule= ruleRealLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getRealLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleRealLiteralRule=ruleRealLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleRealLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleRealLiteralRule"


    // $ANTLR start "ruleRealLiteralRule"
    // InternalOptimisationLanguage.g:2396:1: ruleRealLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleRealLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2402:2: ( ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalOptimisationLanguage.g:2403:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalOptimisationLanguage.g:2403:2: ( ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalOptimisationLanguage.g:2404:3: ( (lv_literal_0_0= RULE_DOUBLE ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalOptimisationLanguage.g:2404:3: ( (lv_literal_0_0= RULE_DOUBLE ) )
            // InternalOptimisationLanguage.g:2405:4: (lv_literal_0_0= RULE_DOUBLE )
            {
            // InternalOptimisationLanguage.g:2405:4: (lv_literal_0_0= RULE_DOUBLE )
            // InternalOptimisationLanguage.g:2406:5: lv_literal_0_0= RULE_DOUBLE
            {
            lv_literal_0_0=(Token)match(input,RULE_DOUBLE,FOLLOW_42); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_literal_0_0, grammarAccess.getRealLiteralRuleAccess().getLiteralDOUBLETerminalRuleCall_0_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getRealLiteralRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"literal",
              						lv_literal_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.DOUBLE");
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:2422:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt39=2;
            int LA39_0 = input.LA(1);

            if ( (LA39_0==RULE_ID||(LA39_0>=49 && LA39_0<=50)) ) {
                alt39=1;
            }
            switch (alt39) {
                case 1 :
                    // InternalOptimisationLanguage.g:2423:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalOptimisationLanguage.g:2423:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalOptimisationLanguage.g:2424:5: lv_prefix_1_0= ruleSiPrefixRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getRealLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0());
                      				
                    }
                    pushFollow(FOLLOW_2);
                    lv_prefix_1_0=ruleSiPrefixRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getRealLiteralRuleRule());
                      					}
                      					set(
                      						current,
                      						"prefix",
                      						lv_prefix_1_0,
                      						"de.evoal.languages.base.dsl.BaseLanguage.SiPrefixRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleRealLiteralRule"


    // $ANTLR start "entryRuleIntegerLiteralRule"
    // InternalOptimisationLanguage.g:2445:1: entryRuleIntegerLiteralRule returns [EObject current=null] : iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF ;
    public final EObject entryRuleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleIntegerLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2445:59: (iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF )
            // InternalOptimisationLanguage.g:2446:2: iv_ruleIntegerLiteralRule= ruleIntegerLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getIntegerLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleIntegerLiteralRule=ruleIntegerLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleIntegerLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleIntegerLiteralRule"


    // $ANTLR start "ruleIntegerLiteralRule"
    // InternalOptimisationLanguage.g:2452:1: ruleIntegerLiteralRule returns [EObject current=null] : ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) ;
    public final EObject ruleIntegerLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;
        AntlrDatatypeRuleToken lv_prefix_1_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2458:2: ( ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? ) )
            // InternalOptimisationLanguage.g:2459:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            {
            // InternalOptimisationLanguage.g:2459:2: ( ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )? )
            // InternalOptimisationLanguage.g:2460:3: ( (lv_literal_0_0= RULE_INT ) ) ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            {
            // InternalOptimisationLanguage.g:2460:3: ( (lv_literal_0_0= RULE_INT ) )
            // InternalOptimisationLanguage.g:2461:4: (lv_literal_0_0= RULE_INT )
            {
            // InternalOptimisationLanguage.g:2461:4: (lv_literal_0_0= RULE_INT )
            // InternalOptimisationLanguage.g:2462:5: lv_literal_0_0= RULE_INT
            {
            lv_literal_0_0=(Token)match(input,RULE_INT,FOLLOW_42); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_literal_0_0, grammarAccess.getIntegerLiteralRuleAccess().getLiteralINTTerminalRuleCall_0_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getIntegerLiteralRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"literal",
              						lv_literal_0_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.INT");
              				
            }

            }


            }

            // InternalOptimisationLanguage.g:2478:3: ( (lv_prefix_1_0= ruleSiPrefixRule ) )?
            int alt40=2;
            int LA40_0 = input.LA(1);

            if ( (LA40_0==RULE_ID||(LA40_0>=49 && LA40_0<=50)) ) {
                alt40=1;
            }
            switch (alt40) {
                case 1 :
                    // InternalOptimisationLanguage.g:2479:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    {
                    // InternalOptimisationLanguage.g:2479:4: (lv_prefix_1_0= ruleSiPrefixRule )
                    // InternalOptimisationLanguage.g:2480:5: lv_prefix_1_0= ruleSiPrefixRule
                    {
                    if ( state.backtracking==0 ) {

                      					newCompositeNode(grammarAccess.getIntegerLiteralRuleAccess().getPrefixSiPrefixRuleParserRuleCall_1_0());
                      				
                    }
                    pushFollow(FOLLOW_2);
                    lv_prefix_1_0=ruleSiPrefixRule();

                    state._fsp--;
                    if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      					if (current==null) {
                      						current = createModelElementForParent(grammarAccess.getIntegerLiteralRuleRule());
                      					}
                      					set(
                      						current,
                      						"prefix",
                      						lv_prefix_1_0,
                      						"de.evoal.languages.base.dsl.BaseLanguage.SiPrefixRule");
                      					afterParserOrEnumRuleCall();
                      				
                    }

                    }


                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleIntegerLiteralRule"


    // $ANTLR start "entryRuleStringLiteralRule"
    // InternalOptimisationLanguage.g:2501:1: entryRuleStringLiteralRule returns [EObject current=null] : iv_ruleStringLiteralRule= ruleStringLiteralRule EOF ;
    public final EObject entryRuleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleStringLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2501:58: (iv_ruleStringLiteralRule= ruleStringLiteralRule EOF )
            // InternalOptimisationLanguage.g:2502:2: iv_ruleStringLiteralRule= ruleStringLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStringLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStringLiteralRule=ruleStringLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStringLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStringLiteralRule"


    // $ANTLR start "ruleStringLiteralRule"
    // InternalOptimisationLanguage.g:2508:1: ruleStringLiteralRule returns [EObject current=null] : ( (lv_literal_0_0= RULE_STRING ) ) ;
    public final EObject ruleStringLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_0_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2514:2: ( ( (lv_literal_0_0= RULE_STRING ) ) )
            // InternalOptimisationLanguage.g:2515:2: ( (lv_literal_0_0= RULE_STRING ) )
            {
            // InternalOptimisationLanguage.g:2515:2: ( (lv_literal_0_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:2516:3: (lv_literal_0_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:2516:3: (lv_literal_0_0= RULE_STRING )
            // InternalOptimisationLanguage.g:2517:4: lv_literal_0_0= RULE_STRING
            {
            lv_literal_0_0=(Token)match(input,RULE_STRING,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              				newLeafNode(lv_literal_0_0, grammarAccess.getStringLiteralRuleAccess().getLiteralSTRINGTerminalRuleCall_0());
              			
            }
            if ( state.backtracking==0 ) {

              				if (current==null) {
              					current = createModelElement(grammarAccess.getStringLiteralRuleRule());
              				}
              				setWithLastConsumed(
              					current,
              					"literal",
              					lv_literal_0_0,
              					"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              			
            }

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStringLiteralRule"


    // $ANTLR start "entryRuleSiPrefixRule"
    // InternalOptimisationLanguage.g:2536:1: entryRuleSiPrefixRule returns [String current=null] : iv_ruleSiPrefixRule= ruleSiPrefixRule EOF ;
    public final String entryRuleSiPrefixRule() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleSiPrefixRule = null;


        try {
            // InternalOptimisationLanguage.g:2536:52: (iv_ruleSiPrefixRule= ruleSiPrefixRule EOF )
            // InternalOptimisationLanguage.g:2537:2: iv_ruleSiPrefixRule= ruleSiPrefixRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getSiPrefixRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleSiPrefixRule=ruleSiPrefixRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleSiPrefixRule.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleSiPrefixRule"


    // $ANTLR start "ruleSiPrefixRule"
    // InternalOptimisationLanguage.g:2543:1: ruleSiPrefixRule returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) ;
    public final AntlrDatatypeRuleToken ruleSiPrefixRule() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_ID_0=null;
        Token kw=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2549:2: ( (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' ) )
            // InternalOptimisationLanguage.g:2550:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            {
            // InternalOptimisationLanguage.g:2550:2: (this_ID_0= RULE_ID | kw= '\\u00B5' | kw= '\\u03BC' )
            int alt41=3;
            switch ( input.LA(1) ) {
            case RULE_ID:
                {
                alt41=1;
                }
                break;
            case 49:
                {
                alt41=2;
                }
                break;
            case 50:
                {
                alt41=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 41, 0, input);

                throw nvae;
            }

            switch (alt41) {
                case 1 :
                    // InternalOptimisationLanguage.g:2551:3: this_ID_0= RULE_ID
                    {
                    this_ID_0=(Token)match(input,RULE_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_ID_0);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_ID_0, grammarAccess.getSiPrefixRuleAccess().getIDTerminalRuleCall_0());
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2559:3: kw= '\\u00B5'
                    {
                    kw=(Token)match(input,49,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getMicroSignKeyword_1());
                      		
                    }

                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2565:3: kw= '\\u03BC'
                    {
                    kw=(Token)match(input,50,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(kw);
                      			newLeafNode(kw, grammarAccess.getSiPrefixRuleAccess().getGreekSmallLetterMuKeyword_2());
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleSiPrefixRule"


    // $ANTLR start "entryRuleBooleanLiteralRule"
    // InternalOptimisationLanguage.g:2574:1: entryRuleBooleanLiteralRule returns [EObject current=null] : iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF ;
    public final EObject entryRuleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleBooleanLiteralRule = null;


        try {
            // InternalOptimisationLanguage.g:2574:59: (iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF )
            // InternalOptimisationLanguage.g:2575:2: iv_ruleBooleanLiteralRule= ruleBooleanLiteralRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getBooleanLiteralRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleBooleanLiteralRule=ruleBooleanLiteralRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleBooleanLiteralRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleBooleanLiteralRule"


    // $ANTLR start "ruleBooleanLiteralRule"
    // InternalOptimisationLanguage.g:2581:1: ruleBooleanLiteralRule returns [EObject current=null] : ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) ;
    public final EObject ruleBooleanLiteralRule() throws RecognitionException {
        EObject current = null;

        Token lv_literal_1_0=null;
        Token otherlv_2=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2587:2: ( ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) ) )
            // InternalOptimisationLanguage.g:2588:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            {
            // InternalOptimisationLanguage.g:2588:2: ( () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' ) )
            // InternalOptimisationLanguage.g:2589:3: () ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            {
            // InternalOptimisationLanguage.g:2589:3: ()
            // InternalOptimisationLanguage.g:2590:4: 
            {
            if ( state.backtracking==0 ) {

              				/* */
              			
            }
            if ( state.backtracking==0 ) {

              				current = forceCreateModelElement(
              					grammarAccess.getBooleanLiteralRuleAccess().getBooleanLiteralAction_0(),
              					current);
              			
            }

            }

            // InternalOptimisationLanguage.g:2599:3: ( ( (lv_literal_1_0= 'true' ) ) | otherlv_2= 'false' )
            int alt42=2;
            int LA42_0 = input.LA(1);

            if ( (LA42_0==51) ) {
                alt42=1;
            }
            else if ( (LA42_0==52) ) {
                alt42=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 42, 0, input);

                throw nvae;
            }
            switch (alt42) {
                case 1 :
                    // InternalOptimisationLanguage.g:2600:4: ( (lv_literal_1_0= 'true' ) )
                    {
                    // InternalOptimisationLanguage.g:2600:4: ( (lv_literal_1_0= 'true' ) )
                    // InternalOptimisationLanguage.g:2601:5: (lv_literal_1_0= 'true' )
                    {
                    // InternalOptimisationLanguage.g:2601:5: (lv_literal_1_0= 'true' )
                    // InternalOptimisationLanguage.g:2602:6: lv_literal_1_0= 'true'
                    {
                    lv_literal_1_0=(Token)match(input,51,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      						newLeafNode(lv_literal_1_0, grammarAccess.getBooleanLiteralRuleAccess().getLiteralTrueKeyword_1_0_0());
                      					
                    }
                    if ( state.backtracking==0 ) {

                      						if (current==null) {
                      							current = createModelElement(grammarAccess.getBooleanLiteralRuleRule());
                      						}
                      						setWithLastConsumed(current, "literal", lv_literal_1_0 != null, "true");
                      					
                    }

                    }


                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2615:4: otherlv_2= 'false'
                    {
                    otherlv_2=(Token)match(input,52,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				newLeafNode(otherlv_2, grammarAccess.getBooleanLiteralRuleAccess().getFalseKeyword_1_1());
                      			
                    }

                    }
                    break;

            }


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleBooleanLiteralRule"


    // $ANTLR start "entryRuleImportRule"
    // InternalOptimisationLanguage.g:2624:1: entryRuleImportRule returns [EObject current=null] : iv_ruleImportRule= ruleImportRule EOF ;
    public final EObject entryRuleImportRule() throws RecognitionException {
        EObject current = null;

        EObject iv_ruleImportRule = null;


        try {
            // InternalOptimisationLanguage.g:2624:51: (iv_ruleImportRule= ruleImportRule EOF )
            // InternalOptimisationLanguage.g:2625:2: iv_ruleImportRule= ruleImportRule EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getImportRuleRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleImportRule=ruleImportRule();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleImportRule; 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleImportRule"


    // $ANTLR start "ruleImportRule"
    // InternalOptimisationLanguage.g:2631:1: ruleImportRule returns [EObject current=null] : (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) ;
    public final EObject ruleImportRule() throws RecognitionException {
        EObject current = null;

        Token otherlv_0=null;
        Token lv_language_1_0=null;
        Token otherlv_2=null;
        Token otherlv_4=null;
        AntlrDatatypeRuleToken lv_importedNamespace_3_0 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2637:2: ( (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' ) )
            // InternalOptimisationLanguage.g:2638:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            {
            // InternalOptimisationLanguage.g:2638:2: (otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';' )
            // InternalOptimisationLanguage.g:2639:3: otherlv_0= 'import' ( (lv_language_1_0= RULE_STRING ) ) otherlv_2= 'from' ( (lv_importedNamespace_3_0= ruleImportTarget ) ) otherlv_4= ';'
            {
            otherlv_0=(Token)match(input,53,FOLLOW_35); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_0, grammarAccess.getImportRuleAccess().getImportKeyword_0());
              		
            }
            // InternalOptimisationLanguage.g:2643:3: ( (lv_language_1_0= RULE_STRING ) )
            // InternalOptimisationLanguage.g:2644:4: (lv_language_1_0= RULE_STRING )
            {
            // InternalOptimisationLanguage.g:2644:4: (lv_language_1_0= RULE_STRING )
            // InternalOptimisationLanguage.g:2645:5: lv_language_1_0= RULE_STRING
            {
            lv_language_1_0=(Token)match(input,RULE_STRING,FOLLOW_43); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					newLeafNode(lv_language_1_0, grammarAccess.getImportRuleAccess().getLanguageSTRINGTerminalRuleCall_1_0());
              				
            }
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElement(grammarAccess.getImportRuleRule());
              					}
              					setWithLastConsumed(
              						current,
              						"language",
              						lv_language_1_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.STRING");
              				
            }

            }


            }

            otherlv_2=(Token)match(input,54,FOLLOW_44); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_2, grammarAccess.getImportRuleAccess().getFromKeyword_2());
              		
            }
            // InternalOptimisationLanguage.g:2665:3: ( (lv_importedNamespace_3_0= ruleImportTarget ) )
            // InternalOptimisationLanguage.g:2666:4: (lv_importedNamespace_3_0= ruleImportTarget )
            {
            // InternalOptimisationLanguage.g:2666:4: (lv_importedNamespace_3_0= ruleImportTarget )
            // InternalOptimisationLanguage.g:2667:5: lv_importedNamespace_3_0= ruleImportTarget
            {
            if ( state.backtracking==0 ) {

              					newCompositeNode(grammarAccess.getImportRuleAccess().getImportedNamespaceImportTargetParserRuleCall_3_0());
              				
            }
            pushFollow(FOLLOW_23);
            lv_importedNamespace_3_0=ruleImportTarget();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              					if (current==null) {
              						current = createModelElementForParent(grammarAccess.getImportRuleRule());
              					}
              					set(
              						current,
              						"importedNamespace",
              						lv_importedNamespace_3_0,
              						"de.evoal.languages.base.dsl.BaseLanguage.ImportTarget");
              					afterParserOrEnumRuleCall();
              				
            }

            }


            }

            otherlv_4=(Token)match(input,34,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			newLeafNode(otherlv_4, grammarAccess.getImportRuleAccess().getSemicolonKeyword_4());
              		
            }

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleImportRule"


    // $ANTLR start "entryRuleImportTarget"
    // InternalOptimisationLanguage.g:2692:1: entryRuleImportTarget returns [String current=null] : iv_ruleImportTarget= ruleImportTarget EOF ;
    public final String entryRuleImportTarget() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleImportTarget = null;


        try {
            // InternalOptimisationLanguage.g:2692:52: (iv_ruleImportTarget= ruleImportTarget EOF )
            // InternalOptimisationLanguage.g:2693:2: iv_ruleImportTarget= ruleImportTarget EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getImportTargetRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleImportTarget=ruleImportTarget();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleImportTarget.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleImportTarget"


    // $ANTLR start "ruleImportTarget"
    // InternalOptimisationLanguage.g:2699:1: ruleImportTarget returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : this_QUOTED_ID_0= RULE_QUOTED_ID ;
    public final AntlrDatatypeRuleToken ruleImportTarget() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2705:2: (this_QUOTED_ID_0= RULE_QUOTED_ID )
            // InternalOptimisationLanguage.g:2706:2: this_QUOTED_ID_0= RULE_QUOTED_ID
            {
            this_QUOTED_ID_0=(Token)match(input,RULE_QUOTED_ID,FOLLOW_2); if (state.failed) return current;
            if ( state.backtracking==0 ) {

              		current.merge(this_QUOTED_ID_0);
              	
            }
            if ( state.backtracking==0 ) {

              		newLeafNode(this_QUOTED_ID_0, grammarAccess.getImportTargetAccess().getQUOTED_IDTerminalRuleCall());
              	
            }

            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleImportTarget"


    // $ANTLR start "entryRuleQualifiedName"
    // InternalOptimisationLanguage.g:2716:1: entryRuleQualifiedName returns [String current=null] : iv_ruleQualifiedName= ruleQualifiedName EOF ;
    public final String entryRuleQualifiedName() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleQualifiedName = null;


        try {
            // InternalOptimisationLanguage.g:2716:53: (iv_ruleQualifiedName= ruleQualifiedName EOF )
            // InternalOptimisationLanguage.g:2717:2: iv_ruleQualifiedName= ruleQualifiedName EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getQualifiedNameRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleQualifiedName=ruleQualifiedName();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleQualifiedName.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleQualifiedName"


    // $ANTLR start "ruleQualifiedName"
    // InternalOptimisationLanguage.g:2723:1: ruleQualifiedName returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) ;
    public final AntlrDatatypeRuleToken ruleQualifiedName() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token kw=null;
        AntlrDatatypeRuleToken this_StringOrId_0 = null;

        AntlrDatatypeRuleToken this_StringOrId_2 = null;



        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2729:2: ( (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* ) )
            // InternalOptimisationLanguage.g:2730:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            {
            // InternalOptimisationLanguage.g:2730:2: (this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )* )
            // InternalOptimisationLanguage.g:2731:3: this_StringOrId_0= ruleStringOrId (kw= '.' this_StringOrId_2= ruleStringOrId )*
            {
            if ( state.backtracking==0 ) {

              			newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_0());
              		
            }
            pushFollow(FOLLOW_40);
            this_StringOrId_0=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {

              			current.merge(this_StringOrId_0);
              		
            }
            if ( state.backtracking==0 ) {

              			afterParserOrEnumRuleCall();
              		
            }
            // InternalOptimisationLanguage.g:2741:3: (kw= '.' this_StringOrId_2= ruleStringOrId )*
            loop43:
            do {
                int alt43=2;
                int LA43_0 = input.LA(1);

                if ( (LA43_0==46) ) {
                    alt43=1;
                }


                switch (alt43) {
            	case 1 :
            	    // InternalOptimisationLanguage.g:2742:4: kw= '.' this_StringOrId_2= ruleStringOrId
            	    {
            	    kw=(Token)match(input,46,FOLLOW_4); if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(kw);
            	      				newLeafNode(kw, grammarAccess.getQualifiedNameAccess().getFullStopKeyword_1_0());
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				newCompositeNode(grammarAccess.getQualifiedNameAccess().getStringOrIdParserRuleCall_1_1());
            	      			
            	    }
            	    pushFollow(FOLLOW_40);
            	    this_StringOrId_2=ruleStringOrId();

            	    state._fsp--;
            	    if (state.failed) return current;
            	    if ( state.backtracking==0 ) {

            	      				current.merge(this_StringOrId_2);
            	      			
            	    }
            	    if ( state.backtracking==0 ) {

            	      				afterParserOrEnumRuleCall();
            	      			
            	    }

            	    }
            	    break;

            	default :
            	    break loop43;
                }
            } while (true);


            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleQualifiedName"


    // $ANTLR start "entryRuleStringOrId"
    // InternalOptimisationLanguage.g:2762:1: entryRuleStringOrId returns [String current=null] : iv_ruleStringOrId= ruleStringOrId EOF ;
    public final String entryRuleStringOrId() throws RecognitionException {
        String current = null;

        AntlrDatatypeRuleToken iv_ruleStringOrId = null;


        try {
            // InternalOptimisationLanguage.g:2762:50: (iv_ruleStringOrId= ruleStringOrId EOF )
            // InternalOptimisationLanguage.g:2763:2: iv_ruleStringOrId= ruleStringOrId EOF
            {
            if ( state.backtracking==0 ) {
               newCompositeNode(grammarAccess.getStringOrIdRule()); 
            }
            pushFollow(FOLLOW_1);
            iv_ruleStringOrId=ruleStringOrId();

            state._fsp--;
            if (state.failed) return current;
            if ( state.backtracking==0 ) {
               current =iv_ruleStringOrId.getText(); 
            }
            match(input,EOF,FOLLOW_2); if (state.failed) return current;

            }

        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "entryRuleStringOrId"


    // $ANTLR start "ruleStringOrId"
    // InternalOptimisationLanguage.g:2769:1: ruleStringOrId returns [AntlrDatatypeRuleToken current=new AntlrDatatypeRuleToken()] : (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) ;
    public final AntlrDatatypeRuleToken ruleStringOrId() throws RecognitionException {
        AntlrDatatypeRuleToken current = new AntlrDatatypeRuleToken();

        Token this_QUOTED_ID_0=null;
        Token this_ID_1=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2775:2: ( (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID ) )
            // InternalOptimisationLanguage.g:2776:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            {
            // InternalOptimisationLanguage.g:2776:2: (this_QUOTED_ID_0= RULE_QUOTED_ID | this_ID_1= RULE_ID )
            int alt44=2;
            int LA44_0 = input.LA(1);

            if ( (LA44_0==RULE_QUOTED_ID) ) {
                alt44=1;
            }
            else if ( (LA44_0==RULE_ID) ) {
                alt44=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 44, 0, input);

                throw nvae;
            }
            switch (alt44) {
                case 1 :
                    // InternalOptimisationLanguage.g:2777:3: this_QUOTED_ID_0= RULE_QUOTED_ID
                    {
                    this_QUOTED_ID_0=(Token)match(input,RULE_QUOTED_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_QUOTED_ID_0);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_QUOTED_ID_0, grammarAccess.getStringOrIdAccess().getQUOTED_IDTerminalRuleCall_0());
                      		
                    }

                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2785:3: this_ID_1= RULE_ID
                    {
                    this_ID_1=(Token)match(input,RULE_ID,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      			current.merge(this_ID_1);
                      		
                    }
                    if ( state.backtracking==0 ) {

                      			newLeafNode(this_ID_1, grammarAccess.getStringOrIdAccess().getIDTerminalRuleCall_1());
                      		
                    }

                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleStringOrId"


    // $ANTLR start "ruleComparisonOperatorRule"
    // InternalOptimisationLanguage.g:2796:1: ruleComparisonOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) ;
    public final Enumerator ruleComparisonOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;
        Token enumLiteral_3=null;
        Token enumLiteral_4=null;
        Token enumLiteral_5=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2802:2: ( ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) ) )
            // InternalOptimisationLanguage.g:2803:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            {
            // InternalOptimisationLanguage.g:2803:2: ( (enumLiteral_0= '>' ) | (enumLiteral_1= '>=' ) | (enumLiteral_2= '=' ) | (enumLiteral_3= '!=' ) | (enumLiteral_4= '<=' ) | (enumLiteral_5= '<' ) )
            int alt45=6;
            switch ( input.LA(1) ) {
            case 55:
                {
                alt45=1;
                }
                break;
            case 56:
                {
                alt45=2;
                }
                break;
            case 57:
                {
                alt45=3;
                }
                break;
            case 58:
                {
                alt45=4;
                }
                break;
            case 59:
                {
                alt45=5;
                }
                break;
            case 60:
                {
                alt45=6;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 45, 0, input);

                throw nvae;
            }

            switch (alt45) {
                case 1 :
                    // InternalOptimisationLanguage.g:2804:3: (enumLiteral_0= '>' )
                    {
                    // InternalOptimisationLanguage.g:2804:3: (enumLiteral_0= '>' )
                    // InternalOptimisationLanguage.g:2805:4: enumLiteral_0= '>'
                    {
                    enumLiteral_0=(Token)match(input,55,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getComparisonOperatorRuleAccess().getGreaterThanEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2812:3: (enumLiteral_1= '>=' )
                    {
                    // InternalOptimisationLanguage.g:2812:3: (enumLiteral_1= '>=' )
                    // InternalOptimisationLanguage.g:2813:4: enumLiteral_1= '>='
                    {
                    enumLiteral_1=(Token)match(input,56,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getComparisonOperatorRuleAccess().getGreaterEqualEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2820:3: (enumLiteral_2= '=' )
                    {
                    // InternalOptimisationLanguage.g:2820:3: (enumLiteral_2= '=' )
                    // InternalOptimisationLanguage.g:2821:4: enumLiteral_2= '='
                    {
                    enumLiteral_2=(Token)match(input,57,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getComparisonOperatorRuleAccess().getEqualEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;
                case 4 :
                    // InternalOptimisationLanguage.g:2828:3: (enumLiteral_3= '!=' )
                    {
                    // InternalOptimisationLanguage.g:2828:3: (enumLiteral_3= '!=' )
                    // InternalOptimisationLanguage.g:2829:4: enumLiteral_3= '!='
                    {
                    enumLiteral_3=(Token)match(input,58,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_3, grammarAccess.getComparisonOperatorRuleAccess().getUnequalEnumLiteralDeclaration_3());
                      			
                    }

                    }


                    }
                    break;
                case 5 :
                    // InternalOptimisationLanguage.g:2836:3: (enumLiteral_4= '<=' )
                    {
                    // InternalOptimisationLanguage.g:2836:3: (enumLiteral_4= '<=' )
                    // InternalOptimisationLanguage.g:2837:4: enumLiteral_4= '<='
                    {
                    enumLiteral_4=(Token)match(input,59,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_4, grammarAccess.getComparisonOperatorRuleAccess().getLessEqualEnumLiteralDeclaration_4());
                      			
                    }

                    }


                    }
                    break;
                case 6 :
                    // InternalOptimisationLanguage.g:2844:3: (enumLiteral_5= '<' )
                    {
                    // InternalOptimisationLanguage.g:2844:3: (enumLiteral_5= '<' )
                    // InternalOptimisationLanguage.g:2845:4: enumLiteral_5= '<'
                    {
                    enumLiteral_5=(Token)match(input,60,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_5, grammarAccess.getComparisonOperatorRuleAccess().getLessThanEnumLiteralDeclaration_5());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleComparisonOperatorRule"


    // $ANTLR start "ruleAddOrSubtractOperatorRule"
    // InternalOptimisationLanguage.g:2855:1: ruleAddOrSubtractOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) ;
    public final Enumerator ruleAddOrSubtractOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2861:2: ( ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) ) )
            // InternalOptimisationLanguage.g:2862:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            {
            // InternalOptimisationLanguage.g:2862:2: ( (enumLiteral_0= '+' ) | (enumLiteral_1= '-' ) )
            int alt46=2;
            int LA46_0 = input.LA(1);

            if ( (LA46_0==61) ) {
                alt46=1;
            }
            else if ( (LA46_0==62) ) {
                alt46=2;
            }
            else {
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 46, 0, input);

                throw nvae;
            }
            switch (alt46) {
                case 1 :
                    // InternalOptimisationLanguage.g:2863:3: (enumLiteral_0= '+' )
                    {
                    // InternalOptimisationLanguage.g:2863:3: (enumLiteral_0= '+' )
                    // InternalOptimisationLanguage.g:2864:4: enumLiteral_0= '+'
                    {
                    enumLiteral_0=(Token)match(input,61,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getAddOrSubtractOperatorRuleAccess().getAddEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2871:3: (enumLiteral_1= '-' )
                    {
                    // InternalOptimisationLanguage.g:2871:3: (enumLiteral_1= '-' )
                    // InternalOptimisationLanguage.g:2872:4: enumLiteral_1= '-'
                    {
                    enumLiteral_1=(Token)match(input,62,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getAddOrSubtractOperatorRuleAccess().getSubtractEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleAddOrSubtractOperatorRule"


    // $ANTLR start "ruleMultiplyDivideModuloOperatorRule"
    // InternalOptimisationLanguage.g:2882:1: ruleMultiplyDivideModuloOperatorRule returns [Enumerator current=null] : ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) ;
    public final Enumerator ruleMultiplyDivideModuloOperatorRule() throws RecognitionException {
        Enumerator current = null;

        Token enumLiteral_0=null;
        Token enumLiteral_1=null;
        Token enumLiteral_2=null;


        	enterRule();

        try {
            // InternalOptimisationLanguage.g:2888:2: ( ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) ) )
            // InternalOptimisationLanguage.g:2889:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            {
            // InternalOptimisationLanguage.g:2889:2: ( (enumLiteral_0= '*' ) | (enumLiteral_1= '/' ) | (enumLiteral_2= '%' ) )
            int alt47=3;
            switch ( input.LA(1) ) {
            case 63:
                {
                alt47=1;
                }
                break;
            case 64:
                {
                alt47=2;
                }
                break;
            case 65:
                {
                alt47=3;
                }
                break;
            default:
                if (state.backtracking>0) {state.failed=true; return current;}
                NoViableAltException nvae =
                    new NoViableAltException("", 47, 0, input);

                throw nvae;
            }

            switch (alt47) {
                case 1 :
                    // InternalOptimisationLanguage.g:2890:3: (enumLiteral_0= '*' )
                    {
                    // InternalOptimisationLanguage.g:2890:3: (enumLiteral_0= '*' )
                    // InternalOptimisationLanguage.g:2891:4: enumLiteral_0= '*'
                    {
                    enumLiteral_0=(Token)match(input,63,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_0, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getMultiplyEnumLiteralDeclaration_0());
                      			
                    }

                    }


                    }
                    break;
                case 2 :
                    // InternalOptimisationLanguage.g:2898:3: (enumLiteral_1= '/' )
                    {
                    // InternalOptimisationLanguage.g:2898:3: (enumLiteral_1= '/' )
                    // InternalOptimisationLanguage.g:2899:4: enumLiteral_1= '/'
                    {
                    enumLiteral_1=(Token)match(input,64,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_1, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getDivideEnumLiteralDeclaration_1());
                      			
                    }

                    }


                    }
                    break;
                case 3 :
                    // InternalOptimisationLanguage.g:2906:3: (enumLiteral_2= '%' )
                    {
                    // InternalOptimisationLanguage.g:2906:3: (enumLiteral_2= '%' )
                    // InternalOptimisationLanguage.g:2907:4: enumLiteral_2= '%'
                    {
                    enumLiteral_2=(Token)match(input,65,FOLLOW_2); if (state.failed) return current;
                    if ( state.backtracking==0 ) {

                      				current = grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2().getEnumLiteral().getInstance();
                      				newLeafNode(enumLiteral_2, grammarAccess.getMultiplyDivideModuloOperatorRuleAccess().getModuloEnumLiteralDeclaration_2());
                      			
                    }

                    }


                    }
                    break;

            }


            }

            if ( state.backtracking==0 ) {

              	leaveRule();

            }
        }

            catch (RecognitionException re) {
                recover(input,re);
                appendSkippedTokens();
            }
        finally {
        }
        return current;
    }
    // $ANTLR end "ruleMultiplyDivideModuloOperatorRule"

    // Delegated rules


    protected DFA28 dfa28 = new DFA28(this);
    static final String dfa_1s = "\14\uffff";
    static final String dfa_2s = "\2\uffff\2\7\6\uffff\2\7";
    static final String dfa_3s = "\1\4\1\uffff\2\20\4\uffff\1\7\1\uffff\2\20";
    static final String dfa_4s = "\1\64\1\uffff\2\101\4\uffff\1\10\1\uffff\2\101";
    static final String dfa_5s = "\1\uffff\1\1\2\uffff\1\3\1\4\1\5\1\6\1\uffff\1\2\2\uffff";
    static final String dfa_6s = "\14\uffff}>";
    static final String[] dfa_7s = {
            "\3\4\1\3\1\2\37\uffff\1\5\1\uffff\1\1\1\uffff\1\6\1\7\1\uffff\2\7\2\uffff\2\4",
            "",
            "\1\4\4\uffff\1\7\1\uffff\1\7\12\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "\1\4\4\uffff\1\7\1\uffff\1\7\12\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "",
            "",
            "",
            "",
            "\1\13\1\12",
            "",
            "\1\4\4\uffff\1\7\1\uffff\1\7\12\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7",
            "\1\4\4\uffff\1\7\1\uffff\1\7\12\uffff\4\7\1\uffff\1\7\1\11\1\7\1\uffff\1\7\2\uffff\1\10\10\uffff\13\7"
    };

    static final short[] dfa_1 = DFA.unpackEncodedString(dfa_1s);
    static final short[] dfa_2 = DFA.unpackEncodedString(dfa_2s);
    static final char[] dfa_3 = DFA.unpackEncodedStringToUnsignedChars(dfa_3s);
    static final char[] dfa_4 = DFA.unpackEncodedStringToUnsignedChars(dfa_4s);
    static final short[] dfa_5 = DFA.unpackEncodedString(dfa_5s);
    static final short[] dfa_6 = DFA.unpackEncodedString(dfa_6s);
    static final short[][] dfa_7 = unpackEncodedStringArray(dfa_7s);

    class DFA28 extends DFA {

        public DFA28(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 28;
            this.eot = dfa_1;
            this.eof = dfa_2;
            this.min = dfa_3;
            this.max = dfa_4;
            this.accept = dfa_5;
            this.special = dfa_6;
            this.transition = dfa_7;
        }
        public String getDescription() {
            return "1552:2: (this_ArrayRule_0= ruleArrayRule | this_CallRule_1= ruleCallRule | this_LiteralRule_2= ruleLiteralRule | (otherlv_3= '(' this_ExpressionRule_4= ruleExpressionRule otherlv_5= ')' ) | this_PathExpressionRule_6= rulePathExpressionRule | this_ReferenceRule_7= ruleReferenceRule )";
        }
    }
 

    public static final BitSet FOLLOW_1 = new BitSet(new long[]{0x0000000000000000L});
    public static final BitSet FOLLOW_2 = new BitSet(new long[]{0x0000000000000002L});
    public static final BitSet FOLLOW_3 = new BitSet(new long[]{0x0020000000008000L});
    public static final BitSet FOLLOW_4 = new BitSet(new long[]{0x0000000000000180L});
    public static final BitSet FOLLOW_5 = new BitSet(new long[]{0x0000000000010000L});
    public static final BitSet FOLLOW_6 = new BitSet(new long[]{0x0000000080060000L});
    public static final BitSet FOLLOW_7 = new BitSet(new long[]{0x0000000080020000L});
    public static final BitSet FOLLOW_8 = new BitSet(new long[]{0x0000000000020000L});
    public static final BitSet FOLLOW_9 = new BitSet(new long[]{0x0000000000080000L});
    public static final BitSet FOLLOW_10 = new BitSet(new long[]{0x0000000000100000L});
    public static final BitSet FOLLOW_11 = new BitSet(new long[]{0x0001800000000000L});
    public static final BitSet FOLLOW_12 = new BitSet(new long[]{0x0000000000600000L});
    public static final BitSet FOLLOW_13 = new BitSet(new long[]{0x0000000000800000L});
    public static final BitSet FOLLOW_14 = new BitSet(new long[]{0x0000000001000000L});
    public static final BitSet FOLLOW_15 = new BitSet(new long[]{0x000000001C000000L});
    public static final BitSet FOLLOW_16 = new BitSet(new long[]{0x0000000102220000L});
    public static final BitSet FOLLOW_17 = new BitSet(new long[]{0x0000000100020000L});
    public static final BitSet FOLLOW_18 = new BitSet(new long[]{0x0000000020000000L});
    public static final BitSet FOLLOW_19 = new BitSet(new long[]{0x6019B540400001F0L});
    public static final BitSet FOLLOW_20 = new BitSet(new long[]{0x0000000100020180L});
    public static final BitSet FOLLOW_21 = new BitSet(new long[]{0x0000000200000000L});
    public static final BitSet FOLLOW_22 = new BitSet(new long[]{0x0000040000000000L});
    public static final BitSet FOLLOW_23 = new BitSet(new long[]{0x0000000400000000L});
    public static final BitSet FOLLOW_24 = new BitSet(new long[]{0x0000000800000002L});
    public static final BitSet FOLLOW_25 = new BitSet(new long[]{0x0000001000000002L});
    public static final BitSet FOLLOW_26 = new BitSet(new long[]{0x0000002000000002L});
    public static final BitSet FOLLOW_27 = new BitSet(new long[]{0x6019B500000001F0L});
    public static final BitSet FOLLOW_28 = new BitSet(new long[]{0x1F80000000000002L});
    public static final BitSet FOLLOW_29 = new BitSet(new long[]{0x6019B500000001F2L});
    public static final BitSet FOLLOW_30 = new BitSet(new long[]{0x8000000000000002L,0x0000000000000003L});
    public static final BitSet FOLLOW_31 = new BitSet(new long[]{0x0000008000000002L});
    public static final BitSet FOLLOW_32 = new BitSet(new long[]{0x0000020000000000L});
    public static final BitSet FOLLOW_33 = new BitSet(new long[]{0x6019BD40400001F0L});
    public static final BitSet FOLLOW_34 = new BitSet(new long[]{0x0000080000200000L});
    public static final BitSet FOLLOW_35 = new BitSet(new long[]{0x0000000000000010L});
    public static final BitSet FOLLOW_36 = new BitSet(new long[]{0x0000010000000000L});
    public static final BitSet FOLLOW_37 = new BitSet(new long[]{0x6019B740400001F0L});
    public static final BitSet FOLLOW_38 = new BitSet(new long[]{0x0000020000200000L});
    public static final BitSet FOLLOW_39 = new BitSet(new long[]{0x0000400000000000L});
    public static final BitSet FOLLOW_40 = new BitSet(new long[]{0x0000400000000002L});
    public static final BitSet FOLLOW_41 = new BitSet(new long[]{0x0000000000020180L});
    public static final BitSet FOLLOW_42 = new BitSet(new long[]{0x0006000000000082L});
    public static final BitSet FOLLOW_43 = new BitSet(new long[]{0x0040000000000000L});
    public static final BitSet FOLLOW_44 = new BitSet(new long[]{0x0000000000000100L});

}