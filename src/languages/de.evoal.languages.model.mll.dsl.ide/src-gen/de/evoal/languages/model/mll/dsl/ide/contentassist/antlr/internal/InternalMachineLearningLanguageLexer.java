package de.evoal.languages.model.mll.dsl.ide.contentassist.antlr.internal;

// Hack: Use our own Lexer superclass by means of import. 
// Currently there is no other way to specify the superclass for the lexer.
import org.eclipse.xtext.ide.editor.contentassist.antlr.internal.Lexer;


import org.antlr.runtime.*;
import java.util.Stack;
import java.util.List;
import java.util.ArrayList;

@SuppressWarnings("all")
public class InternalMachineLearningLanguageLexer extends Lexer {
    public static final int T__50=50;
    public static final int T__59=59;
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
    public static final int RULE_ID=5;
    public static final int RULE_QUOTED_ID=4;
    public static final int RULE_DIGIT=9;
    public static final int RULE_INT=8;
    public static final int T__66=66;
    public static final int RULE_ML_COMMENT=11;
    public static final int T__67=67;
    public static final int T__68=68;
    public static final int T__69=69;
    public static final int T__62=62;
    public static final int T__63=63;
    public static final int T__64=64;
    public static final int T__65=65;
    public static final int T__37=37;
    public static final int T__38=38;
    public static final int T__39=39;
    public static final int T__33=33;
    public static final int T__34=34;
    public static final int T__35=35;
    public static final int T__36=36;
    public static final int T__30=30;
    public static final int T__31=31;
    public static final int T__32=32;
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
    public static final int T__91=91;
    public static final int T__100=100;
    public static final int T__92=92;
    public static final int T__93=93;
    public static final int T__102=102;
    public static final int T__94=94;
    public static final int T__101=101;
    public static final int T__90=90;
    public static final int T__19=19;
    public static final int T__15=15;
    public static final int T__16=16;
    public static final int T__17=17;
    public static final int T__18=18;
    public static final int T__99=99;
    public static final int T__95=95;
    public static final int T__96=96;
    public static final int T__97=97;
    public static final int T__98=98;
    public static final int T__26=26;
    public static final int T__27=27;
    public static final int T__28=28;
    public static final int T__29=29;
    public static final int T__22=22;
    public static final int T__23=23;
    public static final int T__24=24;
    public static final int T__25=25;
    public static final int T__20=20;
    public static final int T__21=21;
    public static final int T__70=70;
    public static final int T__71=71;
    public static final int T__72=72;
    public static final int RULE_STRING=6;
    public static final int RULE_SL_COMMENT=12;
    public static final int RULE_DOUBLE=7;
    public static final int T__77=77;
    public static final int T__78=78;
    public static final int T__118=118;
    public static final int T__79=79;
    public static final int T__73=73;
    public static final int T__115=115;
    public static final int EOF=-1;
    public static final int T__74=74;
    public static final int T__114=114;
    public static final int T__75=75;
    public static final int T__117=117;
    public static final int T__76=76;
    public static final int T__116=116;
    public static final int T__80=80;
    public static final int T__111=111;
    public static final int T__81=81;
    public static final int T__110=110;
    public static final int T__82=82;
    public static final int T__113=113;
    public static final int T__83=83;
    public static final int T__112=112;
    public static final int RULE_WS=13;
    public static final int RULE_ANY_OTHER=14;
    public static final int T__88=88;
    public static final int T__108=108;
    public static final int T__89=89;
    public static final int T__107=107;
    public static final int T__109=109;
    public static final int T__84=84;
    public static final int T__104=104;
    public static final int T__85=85;
    public static final int T__103=103;
    public static final int T__86=86;
    public static final int T__106=106;
    public static final int T__87=87;
    public static final int T__105=105;

    // delegates
    // delegators

    public InternalMachineLearningLanguageLexer() {;} 
    public InternalMachineLearningLanguageLexer(CharStream input) {
        this(input, new RecognizerSharedState());
    }
    public InternalMachineLearningLanguageLexer(CharStream input, RecognizerSharedState state) {
        super(input,state);

    }
    public String getGrammarFileName() { return "InternalMachineLearningLanguage.g"; }

    // $ANTLR start "T__15"
    public final void mT__15() throws RecognitionException {
        try {
            int _type = T__15;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:11:7: ( 'false' )
            // InternalMachineLearningLanguage.g:11:9: 'false'
            {
            match("false"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__15"

    // $ANTLR start "T__16"
    public final void mT__16() throws RecognitionException {
        try {
            int _type = T__16;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12:7: ( '>' )
            // InternalMachineLearningLanguage.g:12:9: '>'
            {
            match('>'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__16"

    // $ANTLR start "T__17"
    public final void mT__17() throws RecognitionException {
        try {
            int _type = T__17;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:13:7: ( '>=' )
            // InternalMachineLearningLanguage.g:13:9: '>='
            {
            match(">="); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__17"

    // $ANTLR start "T__18"
    public final void mT__18() throws RecognitionException {
        try {
            int _type = T__18;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:14:7: ( '=' )
            // InternalMachineLearningLanguage.g:14:9: '='
            {
            match('='); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__18"

    // $ANTLR start "T__19"
    public final void mT__19() throws RecognitionException {
        try {
            int _type = T__19;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:15:7: ( '!=' )
            // InternalMachineLearningLanguage.g:15:9: '!='
            {
            match("!="); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__19"

    // $ANTLR start "T__20"
    public final void mT__20() throws RecognitionException {
        try {
            int _type = T__20;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:16:7: ( '<=' )
            // InternalMachineLearningLanguage.g:16:9: '<='
            {
            match("<="); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__20"

    // $ANTLR start "T__21"
    public final void mT__21() throws RecognitionException {
        try {
            int _type = T__21;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:17:7: ( '<' )
            // InternalMachineLearningLanguage.g:17:9: '<'
            {
            match('<'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__21"

    // $ANTLR start "T__22"
    public final void mT__22() throws RecognitionException {
        try {
            int _type = T__22;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:18:7: ( '+' )
            // InternalMachineLearningLanguage.g:18:9: '+'
            {
            match('+'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__22"

    // $ANTLR start "T__23"
    public final void mT__23() throws RecognitionException {
        try {
            int _type = T__23;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:19:7: ( '-' )
            // InternalMachineLearningLanguage.g:19:9: '-'
            {
            match('-'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__23"

    // $ANTLR start "T__24"
    public final void mT__24() throws RecognitionException {
        try {
            int _type = T__24;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:20:7: ( '*' )
            // InternalMachineLearningLanguage.g:20:9: '*'
            {
            match('*'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__24"

    // $ANTLR start "T__25"
    public final void mT__25() throws RecognitionException {
        try {
            int _type = T__25;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:21:7: ( '/' )
            // InternalMachineLearningLanguage.g:21:9: '/'
            {
            match('/'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__25"

    // $ANTLR start "T__26"
    public final void mT__26() throws RecognitionException {
        try {
            int _type = T__26;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:22:7: ( '%' )
            // InternalMachineLearningLanguage.g:22:9: '%'
            {
            match('%'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__26"

    // $ANTLR start "T__27"
    public final void mT__27() throws RecognitionException {
        try {
            int _type = T__27;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:23:7: ( 'Y' )
            // InternalMachineLearningLanguage.g:23:9: 'Y'
            {
            match('Y'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__27"

    // $ANTLR start "T__28"
    public final void mT__28() throws RecognitionException {
        try {
            int _type = T__28;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:24:7: ( 'Z' )
            // InternalMachineLearningLanguage.g:24:9: 'Z'
            {
            match('Z'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__28"

    // $ANTLR start "T__29"
    public final void mT__29() throws RecognitionException {
        try {
            int _type = T__29;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:25:7: ( 'E' )
            // InternalMachineLearningLanguage.g:25:9: 'E'
            {
            match('E'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__29"

    // $ANTLR start "T__30"
    public final void mT__30() throws RecognitionException {
        try {
            int _type = T__30;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:26:7: ( 'P' )
            // InternalMachineLearningLanguage.g:26:9: 'P'
            {
            match('P'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__30"

    // $ANTLR start "T__31"
    public final void mT__31() throws RecognitionException {
        try {
            int _type = T__31;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:27:7: ( 'T' )
            // InternalMachineLearningLanguage.g:27:9: 'T'
            {
            match('T'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__31"

    // $ANTLR start "T__32"
    public final void mT__32() throws RecognitionException {
        try {
            int _type = T__32;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:28:7: ( 'G' )
            // InternalMachineLearningLanguage.g:28:9: 'G'
            {
            match('G'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__32"

    // $ANTLR start "T__33"
    public final void mT__33() throws RecognitionException {
        try {
            int _type = T__33;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:29:7: ( 'M' )
            // InternalMachineLearningLanguage.g:29:9: 'M'
            {
            match('M'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__33"

    // $ANTLR start "T__34"
    public final void mT__34() throws RecognitionException {
        try {
            int _type = T__34;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:30:7: ( 'k' )
            // InternalMachineLearningLanguage.g:30:9: 'k'
            {
            match('k'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__34"

    // $ANTLR start "T__35"
    public final void mT__35() throws RecognitionException {
        try {
            int _type = T__35;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:31:7: ( 'h' )
            // InternalMachineLearningLanguage.g:31:9: 'h'
            {
            match('h'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__35"

    // $ANTLR start "T__36"
    public final void mT__36() throws RecognitionException {
        try {
            int _type = T__36;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:32:7: ( 'da' )
            // InternalMachineLearningLanguage.g:32:9: 'da'
            {
            match("da"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__36"

    // $ANTLR start "T__37"
    public final void mT__37() throws RecognitionException {
        try {
            int _type = T__37;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:33:7: ( 'd' )
            // InternalMachineLearningLanguage.g:33:9: 'd'
            {
            match('d'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__37"

    // $ANTLR start "T__38"
    public final void mT__38() throws RecognitionException {
        try {
            int _type = T__38;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:34:7: ( 'c' )
            // InternalMachineLearningLanguage.g:34:9: 'c'
            {
            match('c'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__38"

    // $ANTLR start "T__39"
    public final void mT__39() throws RecognitionException {
        try {
            int _type = T__39;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:35:7: ( 'm' )
            // InternalMachineLearningLanguage.g:35:9: 'm'
            {
            match('m'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__39"

    // $ANTLR start "T__40"
    public final void mT__40() throws RecognitionException {
        try {
            int _type = T__40;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:36:7: ( '\\u00B5' )
            // InternalMachineLearningLanguage.g:36:9: '\\u00B5'
            {
            match('\u00B5'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__40"

    // $ANTLR start "T__41"
    public final void mT__41() throws RecognitionException {
        try {
            int _type = T__41;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:37:7: ( 'n' )
            // InternalMachineLearningLanguage.g:37:9: 'n'
            {
            match('n'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__41"

    // $ANTLR start "T__42"
    public final void mT__42() throws RecognitionException {
        try {
            int _type = T__42;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:38:7: ( 'p' )
            // InternalMachineLearningLanguage.g:38:9: 'p'
            {
            match('p'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__42"

    // $ANTLR start "T__43"
    public final void mT__43() throws RecognitionException {
        try {
            int _type = T__43;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:39:7: ( 'f' )
            // InternalMachineLearningLanguage.g:39:9: 'f'
            {
            match('f'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__43"

    // $ANTLR start "T__44"
    public final void mT__44() throws RecognitionException {
        try {
            int _type = T__44;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:40:7: ( 'a' )
            // InternalMachineLearningLanguage.g:40:9: 'a'
            {
            match('a'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__44"

    // $ANTLR start "T__45"
    public final void mT__45() throws RecognitionException {
        try {
            int _type = T__45;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:41:7: ( 'z' )
            // InternalMachineLearningLanguage.g:41:9: 'z'
            {
            match('z'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__45"

    // $ANTLR start "T__46"
    public final void mT__46() throws RecognitionException {
        try {
            int _type = T__46;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:42:7: ( 'y' )
            // InternalMachineLearningLanguage.g:42:9: 'y'
            {
            match('y'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__46"

    // $ANTLR start "T__47"
    public final void mT__47() throws RecognitionException {
        try {
            int _type = T__47;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:43:7: ( 'module' )
            // InternalMachineLearningLanguage.g:43:9: 'module'
            {
            match("module"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__47"

    // $ANTLR start "T__48"
    public final void mT__48() throws RecognitionException {
        try {
            int _type = T__48;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:44:7: ( '{' )
            // InternalMachineLearningLanguage.g:44:9: '{'
            {
            match('{'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__48"

    // $ANTLR start "T__49"
    public final void mT__49() throws RecognitionException {
        try {
            int _type = T__49;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:45:7: ( 'specify' )
            // InternalMachineLearningLanguage.g:45:9: 'specify'
            {
            match("specify"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__49"

    // $ANTLR start "T__50"
    public final void mT__50() throws RecognitionException {
        try {
            int _type = T__50;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:46:7: ( 'model' )
            // InternalMachineLearningLanguage.g:46:9: 'model'
            {
            match("model"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__50"

    // $ANTLR start "T__51"
    public final void mT__51() throws RecognitionException {
        try {
            int _type = T__51;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:47:7: ( '}' )
            // InternalMachineLearningLanguage.g:47:9: '}'
            {
            match('}'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__51"

    // $ANTLR start "T__52"
    public final void mT__52() throws RecognitionException {
        try {
            int _type = T__52;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:48:7: ( 'gof' )
            // InternalMachineLearningLanguage.g:48:9: 'gof'
            {
            match("gof"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__52"

    // $ANTLR start "T__53"
    public final void mT__53() throws RecognitionException {
        try {
            int _type = T__53;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:49:7: ( 'use' )
            // InternalMachineLearningLanguage.g:49:9: 'use'
            {
            match("use"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__53"

    // $ANTLR start "T__54"
    public final void mT__54() throws RecognitionException {
        try {
            int _type = T__54;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:50:7: ( 'cases' )
            // InternalMachineLearningLanguage.g:50:9: 'cases'
            {
            match("cases"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__54"

    // $ANTLR start "T__55"
    public final void mT__55() throws RecognitionException {
        try {
            int _type = T__55;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:51:7: ( 'end' )
            // InternalMachineLearningLanguage.g:51:9: 'end'
            {
            match("end"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__55"

    // $ANTLR start "T__56"
    public final void mT__56() throws RecognitionException {
        try {
            int _type = T__56;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:52:7: ( ';' )
            // InternalMachineLearningLanguage.g:52:9: ';'
            {
            match(';'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__56"

    // $ANTLR start "T__57"
    public final void mT__57() throws RecognitionException {
        try {
            int _type = T__57;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:53:7: ( 'input' )
            // InternalMachineLearningLanguage.g:53:9: 'input'
            {
            match("input"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__57"

    // $ANTLR start "T__58"
    public final void mT__58() throws RecognitionException {
        try {
            int _type = T__58;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:54:7: ( 'features' )
            // InternalMachineLearningLanguage.g:54:9: 'features'
            {
            match("features"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__58"

    // $ANTLR start "T__59"
    public final void mT__59() throws RecognitionException {
        try {
            int _type = T__59;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:55:7: ( 'output' )
            // InternalMachineLearningLanguage.g:55:9: 'output'
            {
            match("output"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__59"

    // $ANTLR start "T__60"
    public final void mT__60() throws RecognitionException {
        try {
            int _type = T__60;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:56:7: ( 'learning' )
            // InternalMachineLearningLanguage.g:56:9: 'learning'
            {
            match("learning"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__60"

    // $ANTLR start "T__61"
    public final void mT__61() throws RecognitionException {
        try {
            int _type = T__61;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:57:7: ( 'from' )
            // InternalMachineLearningLanguage.g:57:9: 'from'
            {
            match("from"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__61"

    // $ANTLR start "T__62"
    public final void mT__62() throws RecognitionException {
        try {
            int _type = T__62;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:58:7: ( '[' )
            // InternalMachineLearningLanguage.g:58:9: '['
            {
            match('['); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__62"

    // $ANTLR start "T__63"
    public final void mT__63() throws RecognitionException {
        try {
            int _type = T__63;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:59:7: ( ']' )
            // InternalMachineLearningLanguage.g:59:9: ']'
            {
            match(']'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__63"

    // $ANTLR start "T__64"
    public final void mT__64() throws RecognitionException {
        try {
            int _type = T__64;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:60:7: ( 'serialise' )
            // InternalMachineLearningLanguage.g:60:9: 'serialise'
            {
            match("serialise"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__64"

    // $ANTLR start "T__65"
    public final void mT__65() throws RecognitionException {
        try {
            int _type = T__65;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:61:7: ( 'to' )
            // InternalMachineLearningLanguage.g:61:9: 'to'
            {
            match("to"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__65"

    // $ANTLR start "T__66"
    public final void mT__66() throws RecognitionException {
        try {
            int _type = T__66;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:62:7: ( ',' )
            // InternalMachineLearningLanguage.g:62:9: ','
            {
            match(','); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__66"

    // $ANTLR start "T__67"
    public final void mT__67() throws RecognitionException {
        try {
            int _type = T__67;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:63:7: ( 'testing' )
            // InternalMachineLearningLanguage.g:63:9: 'testing'
            {
            match("testing"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__67"

    // $ANTLR start "T__68"
    public final void mT__68() throws RecognitionException {
        try {
            int _type = T__68;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:64:7: ( 'with' )
            // InternalMachineLearningLanguage.g:64:9: 'with'
            {
            match("with"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__68"

    // $ANTLR start "T__69"
    public final void mT__69() throws RecognitionException {
        try {
            int _type = T__69;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:65:7: ( 'assessing' )
            // InternalMachineLearningLanguage.g:65:9: 'assessing'
            {
            match("assessing"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__69"

    // $ANTLR start "T__70"
    public final void mT__70() throws RecognitionException {
        try {
            int _type = T__70;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:66:7: ( 'and' )
            // InternalMachineLearningLanguage.g:66:9: 'and'
            {
            match("and"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__70"

    // $ANTLR start "T__71"
    public final void mT__71() throws RecognitionException {
        try {
            int _type = T__71;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:67:7: ( 'steps' )
            // InternalMachineLearningLanguage.g:67:9: 'steps'
            {
            match("steps"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__71"

    // $ANTLR start "T__72"
    public final void mT__72() throws RecognitionException {
        try {
            int _type = T__72;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:68:7: ( 'begin' )
            // InternalMachineLearningLanguage.g:68:9: 'begin'
            {
            match("begin"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__72"

    // $ANTLR start "T__73"
    public final void mT__73() throws RecognitionException {
        try {
            int _type = T__73;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:69:7: ( 'resampling' )
            // InternalMachineLearningLanguage.g:69:9: 'resampling'
            {
            match("resampling"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__73"

    // $ANTLR start "T__74"
    public final void mT__74() throws RecognitionException {
        try {
            int _type = T__74;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:70:7: ( 'pipeline' )
            // InternalMachineLearningLanguage.g:70:9: 'pipeline'
            {
            match("pipeline"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__74"

    // $ANTLR start "T__75"
    public final void mT__75() throws RecognitionException {
        try {
            int _type = T__75;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:71:7: ( 'step' )
            // InternalMachineLearningLanguage.g:71:9: 'step'
            {
            match("step"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__75"

    // $ANTLR start "T__76"
    public final void mT__76() throws RecognitionException {
        try {
            int _type = T__76;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:72:7: ( 'component' )
            // InternalMachineLearningLanguage.g:72:9: 'component'
            {
            match("component"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__76"

    // $ANTLR start "T__77"
    public final void mT__77() throws RecognitionException {
        try {
            int _type = T__77;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:73:7: ( 'reads' )
            // InternalMachineLearningLanguage.g:73:9: 'reads'
            {
            match("reads"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__77"

    // $ANTLR start "T__78"
    public final void mT__78() throws RecognitionException {
        try {
            int _type = T__78;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:74:7: ( 'writes' )
            // InternalMachineLearningLanguage.g:74:9: 'writes'
            {
            match("writes"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__78"

    // $ANTLR start "T__79"
    public final void mT__79() throws RecognitionException {
        try {
            int _type = T__79;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:75:7: ( 'for' )
            // InternalMachineLearningLanguage.g:75:9: 'for'
            {
            match("for"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__79"

    // $ANTLR start "T__80"
    public final void mT__80() throws RecognitionException {
        try {
            int _type = T__80;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:76:7: ( 'in' )
            // InternalMachineLearningLanguage.g:76:9: 'in'
            {
            match("in"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__80"

    // $ANTLR start "T__81"
    public final void mT__81() throws RecognitionException {
        try {
            int _type = T__81;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:77:7: ( 'increment' )
            // InternalMachineLearningLanguage.g:77:9: 'increment'
            {
            match("increment"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__81"

    // $ANTLR start "T__82"
    public final void mT__82() throws RecognitionException {
        try {
            int _type = T__82;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:78:7: ( 'by' )
            // InternalMachineLearningLanguage.g:78:9: 'by'
            {
            match("by"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__82"

    // $ANTLR start "T__83"
    public final void mT__83() throws RecognitionException {
        try {
            int _type = T__83;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:79:7: ( 'write' )
            // InternalMachineLearningLanguage.g:79:9: 'write'
            {
            match("write"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__83"

    // $ANTLR start "T__84"
    public final void mT__84() throws RecognitionException {
        try {
            int _type = T__84;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:80:7: ( 'samples' )
            // InternalMachineLearningLanguage.g:80:9: 'samples'
            {
            match("samples"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__84"

    // $ANTLR start "T__85"
    public final void mT__85() throws RecognitionException {
        try {
            int _type = T__85;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:81:7: ( 'executing' )
            // InternalMachineLearningLanguage.g:81:9: 'executing'
            {
            match("executing"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__85"

    // $ANTLR start "T__86"
    public final void mT__86() throws RecognitionException {
        try {
            int _type = T__86;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:82:7: ( '(' )
            // InternalMachineLearningLanguage.g:82:9: '('
            {
            match('('); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__86"

    // $ANTLR start "T__87"
    public final void mT__87() throws RecognitionException {
        try {
            int _type = T__87;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:83:7: ( ')' )
            // InternalMachineLearningLanguage.g:83:9: ')'
            {
            match(')'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__87"

    // $ANTLR start "T__88"
    public final void mT__88() throws RecognitionException {
        try {
            int _type = T__88;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:84:7: ( 'OR' )
            // InternalMachineLearningLanguage.g:84:9: 'OR'
            {
            match("OR"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__88"

    // $ANTLR start "T__89"
    public final void mT__89() throws RecognitionException {
        try {
            int _type = T__89;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:85:7: ( 'XOR' )
            // InternalMachineLearningLanguage.g:85:9: 'XOR'
            {
            match("XOR"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__89"

    // $ANTLR start "T__90"
    public final void mT__90() throws RecognitionException {
        try {
            int _type = T__90;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:86:7: ( 'AND' )
            // InternalMachineLearningLanguage.g:86:9: 'AND'
            {
            match("AND"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__90"

    // $ANTLR start "T__91"
    public final void mT__91() throws RecognitionException {
        try {
            int _type = T__91;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:87:7: ( '^' )
            // InternalMachineLearningLanguage.g:87:9: '^'
            {
            match('^'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__91"

    // $ANTLR start "T__92"
    public final void mT__92() throws RecognitionException {
        try {
            int _type = T__92;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:88:7: ( 'path' )
            // InternalMachineLearningLanguage.g:88:9: 'path'
            {
            match("path"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__92"

    // $ANTLR start "T__93"
    public final void mT__93() throws RecognitionException {
        try {
            int _type = T__93;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:89:7: ( 'self' )
            // InternalMachineLearningLanguage.g:89:9: 'self'
            {
            match("self"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__93"

    // $ANTLR start "T__94"
    public final void mT__94() throws RecognitionException {
        try {
            int _type = T__94;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:90:7: ( 'value' )
            // InternalMachineLearningLanguage.g:90:9: 'value'
            {
            match("value"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__94"

    // $ANTLR start "T__95"
    public final void mT__95() throws RecognitionException {
        try {
            int _type = T__95;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:91:7: ( 'data' )
            // InternalMachineLearningLanguage.g:91:9: 'data'
            {
            match("data"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__95"

    // $ANTLR start "T__96"
    public final void mT__96() throws RecognitionException {
        try {
            int _type = T__96;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:92:7: ( 'instance' )
            // InternalMachineLearningLanguage.g:92:9: 'instance'
            {
            match("instance"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__96"

    // $ANTLR start "T__97"
    public final void mT__97() throws RecognitionException {
        try {
            int _type = T__97;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:93:7: ( ':=' )
            // InternalMachineLearningLanguage.g:93:9: ':='
            {
            match(":="); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__97"

    // $ANTLR start "T__98"
    public final void mT__98() throws RecognitionException {
        try {
            int _type = T__98;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:94:7: ( '@' )
            // InternalMachineLearningLanguage.g:94:9: '@'
            {
            match('@'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__98"

    // $ANTLR start "T__99"
    public final void mT__99() throws RecognitionException {
        try {
            int _type = T__99;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:95:7: ( ':' )
            // InternalMachineLearningLanguage.g:95:9: ':'
            {
            match(':'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__99"

    // $ANTLR start "T__100"
    public final void mT__100() throws RecognitionException {
        try {
            int _type = T__100;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:96:8: ( 'enum' )
            // InternalMachineLearningLanguage.g:96:10: 'enum'
            {
            match("enum"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__100"

    // $ANTLR start "T__101"
    public final void mT__101() throws RecognitionException {
        try {
            int _type = T__101;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:97:8: ( 'literal' )
            // InternalMachineLearningLanguage.g:97:10: 'literal'
            {
            match("literal"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__101"

    // $ANTLR start "T__102"
    public final void mT__102() throws RecognitionException {
        try {
            int _type = T__102;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:98:8: ( 'string' )
            // InternalMachineLearningLanguage.g:98:10: 'string'
            {
            match("string"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__102"

    // $ANTLR start "T__103"
    public final void mT__103() throws RecognitionException {
        try {
            int _type = T__103;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:99:8: ( 'expression' )
            // InternalMachineLearningLanguage.g:99:10: 'expression'
            {
            match("expression"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__103"

    // $ANTLR start "T__104"
    public final void mT__104() throws RecognitionException {
        try {
            int _type = T__104;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:100:8: ( 'int' )
            // InternalMachineLearningLanguage.g:100:10: 'int'
            {
            match("int"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__104"

    // $ANTLR start "T__105"
    public final void mT__105() throws RecognitionException {
        try {
            int _type = T__105;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:101:8: ( 'real' )
            // InternalMachineLearningLanguage.g:101:10: 'real'
            {
            match("real"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__105"

    // $ANTLR start "T__106"
    public final void mT__106() throws RecognitionException {
        try {
            int _type = T__106;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:102:8: ( 'boolean' )
            // InternalMachineLearningLanguage.g:102:10: 'boolean'
            {
            match("boolean"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__106"

    // $ANTLR start "T__107"
    public final void mT__107() throws RecognitionException {
        try {
            int _type = T__107;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:103:8: ( 'void' )
            // InternalMachineLearningLanguage.g:103:10: 'void'
            {
            match("void"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__107"

    // $ANTLR start "T__108"
    public final void mT__108() throws RecognitionException {
        try {
            int _type = T__108;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:104:8: ( 'array' )
            // InternalMachineLearningLanguage.g:104:10: 'array'
            {
            match("array"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__108"

    // $ANTLR start "T__109"
    public final void mT__109() throws RecognitionException {
        try {
            int _type = T__109;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:105:8: ( 'import' )
            // InternalMachineLearningLanguage.g:105:10: 'import'
            {
            match("import"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__109"

    // $ANTLR start "T__110"
    public final void mT__110() throws RecognitionException {
        try {
            int _type = T__110;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:106:8: ( '.' )
            // InternalMachineLearningLanguage.g:106:10: '.'
            {
            match('.'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__110"

    // $ANTLR start "T__111"
    public final void mT__111() throws RecognitionException {
        try {
            int _type = T__111;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:107:8: ( 'learning-task' )
            // InternalMachineLearningLanguage.g:107:10: 'learning-task'
            {
            match("learning-task"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__111"

    // $ANTLR start "T__112"
    public final void mT__112() throws RecognitionException {
        try {
            int _type = T__112;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:108:8: ( 'validation' )
            // InternalMachineLearningLanguage.g:108:10: 'validation'
            {
            match("validation"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__112"

    // $ANTLR start "T__113"
    public final void mT__113() throws RecognitionException {
        try {
            int _type = T__113;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:109:8: ( 'preparation' )
            // InternalMachineLearningLanguage.g:109:10: 'preparation'
            {
            match("preparation"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__113"

    // $ANTLR start "T__114"
    public final void mT__114() throws RecognitionException {
        try {
            int _type = T__114;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:110:8: ( 'predicting' )
            // InternalMachineLearningLanguage.g:110:10: 'predicting'
            {
            match("predicting"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__114"

    // $ANTLR start "T__115"
    public final void mT__115() throws RecognitionException {
        try {
            int _type = T__115;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:111:8: ( 'all' )
            // InternalMachineLearningLanguage.g:111:10: 'all'
            {
            match("all"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__115"

    // $ANTLR start "T__116"
    public final void mT__116() throws RecognitionException {
        try {
            int _type = T__116;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:112:8: ( '!' )
            // InternalMachineLearningLanguage.g:112:10: '!'
            {
            match('!'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__116"

    // $ANTLR start "T__117"
    public final void mT__117() throws RecognitionException {
        try {
            int _type = T__117;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:113:8: ( 'true' )
            // InternalMachineLearningLanguage.g:113:10: 'true'
            {
            match("true"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__117"

    // $ANTLR start "T__118"
    public final void mT__118() throws RecognitionException {
        try {
            int _type = T__118;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:114:8: ( 'optional' )
            // InternalMachineLearningLanguage.g:114:10: 'optional'
            {
            match("optional"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "T__118"

    // $ANTLR start "RULE_DIGIT"
    public final void mRULE_DIGIT() throws RecognitionException {
        try {
            // InternalMachineLearningLanguage.g:12918:21: ( '0' .. '9' )
            // InternalMachineLearningLanguage.g:12918:23: '0' .. '9'
            {
            matchRange('0','9'); 

            }

        }
        finally {
        }
    }
    // $ANTLR end "RULE_DIGIT"

    // $ANTLR start "RULE_EXPONENT"
    public final void mRULE_EXPONENT() throws RecognitionException {
        try {
            // InternalMachineLearningLanguage.g:12920:24: ( 'e' ( '+' | '-' )? ( RULE_DIGIT )+ )
            // InternalMachineLearningLanguage.g:12920:26: 'e' ( '+' | '-' )? ( RULE_DIGIT )+
            {
            match('e'); 
            // InternalMachineLearningLanguage.g:12920:30: ( '+' | '-' )?
            int alt1=2;
            int LA1_0 = input.LA(1);

            if ( (LA1_0=='+'||LA1_0=='-') ) {
                alt1=1;
            }
            switch (alt1) {
                case 1 :
                    // InternalMachineLearningLanguage.g:
                    {
                    if ( input.LA(1)=='+'||input.LA(1)=='-' ) {
                        input.consume();

                    }
                    else {
                        MismatchedSetException mse = new MismatchedSetException(null,input);
                        recover(mse);
                        throw mse;}


                    }
                    break;

            }

            // InternalMachineLearningLanguage.g:12920:41: ( RULE_DIGIT )+
            int cnt2=0;
            loop2:
            do {
                int alt2=2;
                int LA2_0 = input.LA(1);

                if ( ((LA2_0>='0' && LA2_0<='9')) ) {
                    alt2=1;
                }


                switch (alt2) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12920:41: RULE_DIGIT
            	    {
            	    mRULE_DIGIT(); 

            	    }
            	    break;

            	default :
            	    if ( cnt2 >= 1 ) break loop2;
                        EarlyExitException eee =
                            new EarlyExitException(2, input);
                        throw eee;
                }
                cnt2++;
            } while (true);


            }

        }
        finally {
        }
    }
    // $ANTLR end "RULE_EXPONENT"

    // $ANTLR start "RULE_INT"
    public final void mRULE_INT() throws RecognitionException {
        try {
            int _type = RULE_INT;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12922:10: ( ( RULE_DIGIT )+ )
            // InternalMachineLearningLanguage.g:12922:12: ( RULE_DIGIT )+
            {
            // InternalMachineLearningLanguage.g:12922:12: ( RULE_DIGIT )+
            int cnt3=0;
            loop3:
            do {
                int alt3=2;
                int LA3_0 = input.LA(1);

                if ( ((LA3_0>='0' && LA3_0<='9')) ) {
                    alt3=1;
                }


                switch (alt3) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12922:12: RULE_DIGIT
            	    {
            	    mRULE_DIGIT(); 

            	    }
            	    break;

            	default :
            	    if ( cnt3 >= 1 ) break loop3;
                        EarlyExitException eee =
                            new EarlyExitException(3, input);
                        throw eee;
                }
                cnt3++;
            } while (true);


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_INT"

    // $ANTLR start "RULE_DOUBLE"
    public final void mRULE_DOUBLE() throws RecognitionException {
        try {
            int _type = RULE_DOUBLE;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12924:13: ( ( ( RULE_DIGIT )+ RULE_EXPONENT | ( RULE_DIGIT )+ '.' ( RULE_DIGIT )* ( RULE_EXPONENT )? ) )
            // InternalMachineLearningLanguage.g:12924:15: ( ( RULE_DIGIT )+ RULE_EXPONENT | ( RULE_DIGIT )+ '.' ( RULE_DIGIT )* ( RULE_EXPONENT )? )
            {
            // InternalMachineLearningLanguage.g:12924:15: ( ( RULE_DIGIT )+ RULE_EXPONENT | ( RULE_DIGIT )+ '.' ( RULE_DIGIT )* ( RULE_EXPONENT )? )
            int alt8=2;
            alt8 = dfa8.predict(input);
            switch (alt8) {
                case 1 :
                    // InternalMachineLearningLanguage.g:12924:16: ( RULE_DIGIT )+ RULE_EXPONENT
                    {
                    // InternalMachineLearningLanguage.g:12924:16: ( RULE_DIGIT )+
                    int cnt4=0;
                    loop4:
                    do {
                        int alt4=2;
                        int LA4_0 = input.LA(1);

                        if ( ((LA4_0>='0' && LA4_0<='9')) ) {
                            alt4=1;
                        }


                        switch (alt4) {
                    	case 1 :
                    	    // InternalMachineLearningLanguage.g:12924:16: RULE_DIGIT
                    	    {
                    	    mRULE_DIGIT(); 

                    	    }
                    	    break;

                    	default :
                    	    if ( cnt4 >= 1 ) break loop4;
                                EarlyExitException eee =
                                    new EarlyExitException(4, input);
                                throw eee;
                        }
                        cnt4++;
                    } while (true);

                    mRULE_EXPONENT(); 

                    }
                    break;
                case 2 :
                    // InternalMachineLearningLanguage.g:12924:42: ( RULE_DIGIT )+ '.' ( RULE_DIGIT )* ( RULE_EXPONENT )?
                    {
                    // InternalMachineLearningLanguage.g:12924:42: ( RULE_DIGIT )+
                    int cnt5=0;
                    loop5:
                    do {
                        int alt5=2;
                        int LA5_0 = input.LA(1);

                        if ( ((LA5_0>='0' && LA5_0<='9')) ) {
                            alt5=1;
                        }


                        switch (alt5) {
                    	case 1 :
                    	    // InternalMachineLearningLanguage.g:12924:42: RULE_DIGIT
                    	    {
                    	    mRULE_DIGIT(); 

                    	    }
                    	    break;

                    	default :
                    	    if ( cnt5 >= 1 ) break loop5;
                                EarlyExitException eee =
                                    new EarlyExitException(5, input);
                                throw eee;
                        }
                        cnt5++;
                    } while (true);

                    match('.'); 
                    // InternalMachineLearningLanguage.g:12924:58: ( RULE_DIGIT )*
                    loop6:
                    do {
                        int alt6=2;
                        int LA6_0 = input.LA(1);

                        if ( ((LA6_0>='0' && LA6_0<='9')) ) {
                            alt6=1;
                        }


                        switch (alt6) {
                    	case 1 :
                    	    // InternalMachineLearningLanguage.g:12924:58: RULE_DIGIT
                    	    {
                    	    mRULE_DIGIT(); 

                    	    }
                    	    break;

                    	default :
                    	    break loop6;
                        }
                    } while (true);

                    // InternalMachineLearningLanguage.g:12924:70: ( RULE_EXPONENT )?
                    int alt7=2;
                    int LA7_0 = input.LA(1);

                    if ( (LA7_0=='e') ) {
                        alt7=1;
                    }
                    switch (alt7) {
                        case 1 :
                            // InternalMachineLearningLanguage.g:12924:70: RULE_EXPONENT
                            {
                            mRULE_EXPONENT(); 

                            }
                            break;

                    }


                    }
                    break;

            }


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_DOUBLE"

    // $ANTLR start "RULE_STRING"
    public final void mRULE_STRING() throws RecognitionException {
        try {
            int _type = RULE_STRING;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12926:13: ( '\"' ( '\\\\' . | ~ ( ( '\\\\' | '\"' ) ) )* '\"' )
            // InternalMachineLearningLanguage.g:12926:15: '\"' ( '\\\\' . | ~ ( ( '\\\\' | '\"' ) ) )* '\"'
            {
            match('\"'); 
            // InternalMachineLearningLanguage.g:12926:19: ( '\\\\' . | ~ ( ( '\\\\' | '\"' ) ) )*
            loop9:
            do {
                int alt9=3;
                int LA9_0 = input.LA(1);

                if ( (LA9_0=='\\') ) {
                    alt9=1;
                }
                else if ( ((LA9_0>='\u0000' && LA9_0<='!')||(LA9_0>='#' && LA9_0<='[')||(LA9_0>=']' && LA9_0<='\uFFFF')) ) {
                    alt9=2;
                }


                switch (alt9) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12926:20: '\\\\' .
            	    {
            	    match('\\'); 
            	    matchAny(); 

            	    }
            	    break;
            	case 2 :
            	    // InternalMachineLearningLanguage.g:12926:27: ~ ( ( '\\\\' | '\"' ) )
            	    {
            	    if ( (input.LA(1)>='\u0000' && input.LA(1)<='!')||(input.LA(1)>='#' && input.LA(1)<='[')||(input.LA(1)>=']' && input.LA(1)<='\uFFFF') ) {
            	        input.consume();

            	    }
            	    else {
            	        MismatchedSetException mse = new MismatchedSetException(null,input);
            	        recover(mse);
            	        throw mse;}


            	    }
            	    break;

            	default :
            	    break loop9;
                }
            } while (true);

            match('\"'); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_STRING"

    // $ANTLR start "RULE_QUOTED_ID"
    public final void mRULE_QUOTED_ID() throws RecognitionException {
        try {
            int _type = RULE_QUOTED_ID;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12928:16: ( '\\'' ( '\\\\' . | ~ ( ( '\\\\' | '\\'' ) ) )* '\\'' )
            // InternalMachineLearningLanguage.g:12928:18: '\\'' ( '\\\\' . | ~ ( ( '\\\\' | '\\'' ) ) )* '\\''
            {
            match('\''); 
            // InternalMachineLearningLanguage.g:12928:23: ( '\\\\' . | ~ ( ( '\\\\' | '\\'' ) ) )*
            loop10:
            do {
                int alt10=3;
                int LA10_0 = input.LA(1);

                if ( (LA10_0=='\\') ) {
                    alt10=1;
                }
                else if ( ((LA10_0>='\u0000' && LA10_0<='&')||(LA10_0>='(' && LA10_0<='[')||(LA10_0>=']' && LA10_0<='\uFFFF')) ) {
                    alt10=2;
                }


                switch (alt10) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12928:24: '\\\\' .
            	    {
            	    match('\\'); 
            	    matchAny(); 

            	    }
            	    break;
            	case 2 :
            	    // InternalMachineLearningLanguage.g:12928:31: ~ ( ( '\\\\' | '\\'' ) )
            	    {
            	    if ( (input.LA(1)>='\u0000' && input.LA(1)<='&')||(input.LA(1)>='(' && input.LA(1)<='[')||(input.LA(1)>=']' && input.LA(1)<='\uFFFF') ) {
            	        input.consume();

            	    }
            	    else {
            	        MismatchedSetException mse = new MismatchedSetException(null,input);
            	        recover(mse);
            	        throw mse;}


            	    }
            	    break;

            	default :
            	    break loop10;
                }
            } while (true);

            match('\''); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_QUOTED_ID"

    // $ANTLR start "RULE_ID"
    public final void mRULE_ID() throws RecognitionException {
        try {
            int _type = RULE_ID;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12930:9: ( ( '^' )? ( 'a' .. 'z' | 'A' .. 'Z' | '_' ) ( 'a' .. 'z' | 'A' .. 'Z' | '_' | '0' .. '9' )* )
            // InternalMachineLearningLanguage.g:12930:11: ( '^' )? ( 'a' .. 'z' | 'A' .. 'Z' | '_' ) ( 'a' .. 'z' | 'A' .. 'Z' | '_' | '0' .. '9' )*
            {
            // InternalMachineLearningLanguage.g:12930:11: ( '^' )?
            int alt11=2;
            int LA11_0 = input.LA(1);

            if ( (LA11_0=='^') ) {
                alt11=1;
            }
            switch (alt11) {
                case 1 :
                    // InternalMachineLearningLanguage.g:12930:11: '^'
                    {
                    match('^'); 

                    }
                    break;

            }

            if ( (input.LA(1)>='A' && input.LA(1)<='Z')||input.LA(1)=='_'||(input.LA(1)>='a' && input.LA(1)<='z') ) {
                input.consume();

            }
            else {
                MismatchedSetException mse = new MismatchedSetException(null,input);
                recover(mse);
                throw mse;}

            // InternalMachineLearningLanguage.g:12930:40: ( 'a' .. 'z' | 'A' .. 'Z' | '_' | '0' .. '9' )*
            loop12:
            do {
                int alt12=2;
                int LA12_0 = input.LA(1);

                if ( ((LA12_0>='0' && LA12_0<='9')||(LA12_0>='A' && LA12_0<='Z')||LA12_0=='_'||(LA12_0>='a' && LA12_0<='z')) ) {
                    alt12=1;
                }


                switch (alt12) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:
            	    {
            	    if ( (input.LA(1)>='0' && input.LA(1)<='9')||(input.LA(1)>='A' && input.LA(1)<='Z')||input.LA(1)=='_'||(input.LA(1)>='a' && input.LA(1)<='z') ) {
            	        input.consume();

            	    }
            	    else {
            	        MismatchedSetException mse = new MismatchedSetException(null,input);
            	        recover(mse);
            	        throw mse;}


            	    }
            	    break;

            	default :
            	    break loop12;
                }
            } while (true);


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_ID"

    // $ANTLR start "RULE_ML_COMMENT"
    public final void mRULE_ML_COMMENT() throws RecognitionException {
        try {
            int _type = RULE_ML_COMMENT;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12932:17: ( '/*' ( options {greedy=false; } : . )* '*/' )
            // InternalMachineLearningLanguage.g:12932:19: '/*' ( options {greedy=false; } : . )* '*/'
            {
            match("/*"); 

            // InternalMachineLearningLanguage.g:12932:24: ( options {greedy=false; } : . )*
            loop13:
            do {
                int alt13=2;
                int LA13_0 = input.LA(1);

                if ( (LA13_0=='*') ) {
                    int LA13_1 = input.LA(2);

                    if ( (LA13_1=='/') ) {
                        alt13=2;
                    }
                    else if ( ((LA13_1>='\u0000' && LA13_1<='.')||(LA13_1>='0' && LA13_1<='\uFFFF')) ) {
                        alt13=1;
                    }


                }
                else if ( ((LA13_0>='\u0000' && LA13_0<=')')||(LA13_0>='+' && LA13_0<='\uFFFF')) ) {
                    alt13=1;
                }


                switch (alt13) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12932:52: .
            	    {
            	    matchAny(); 

            	    }
            	    break;

            	default :
            	    break loop13;
                }
            } while (true);

            match("*/"); 


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_ML_COMMENT"

    // $ANTLR start "RULE_SL_COMMENT"
    public final void mRULE_SL_COMMENT() throws RecognitionException {
        try {
            int _type = RULE_SL_COMMENT;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12934:17: ( '//' (~ ( ( '\\n' | '\\r' ) ) )* ( ( '\\r' )? '\\n' )? )
            // InternalMachineLearningLanguage.g:12934:19: '//' (~ ( ( '\\n' | '\\r' ) ) )* ( ( '\\r' )? '\\n' )?
            {
            match("//"); 

            // InternalMachineLearningLanguage.g:12934:24: (~ ( ( '\\n' | '\\r' ) ) )*
            loop14:
            do {
                int alt14=2;
                int LA14_0 = input.LA(1);

                if ( ((LA14_0>='\u0000' && LA14_0<='\t')||(LA14_0>='\u000B' && LA14_0<='\f')||(LA14_0>='\u000E' && LA14_0<='\uFFFF')) ) {
                    alt14=1;
                }


                switch (alt14) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:12934:24: ~ ( ( '\\n' | '\\r' ) )
            	    {
            	    if ( (input.LA(1)>='\u0000' && input.LA(1)<='\t')||(input.LA(1)>='\u000B' && input.LA(1)<='\f')||(input.LA(1)>='\u000E' && input.LA(1)<='\uFFFF') ) {
            	        input.consume();

            	    }
            	    else {
            	        MismatchedSetException mse = new MismatchedSetException(null,input);
            	        recover(mse);
            	        throw mse;}


            	    }
            	    break;

            	default :
            	    break loop14;
                }
            } while (true);

            // InternalMachineLearningLanguage.g:12934:40: ( ( '\\r' )? '\\n' )?
            int alt16=2;
            int LA16_0 = input.LA(1);

            if ( (LA16_0=='\n'||LA16_0=='\r') ) {
                alt16=1;
            }
            switch (alt16) {
                case 1 :
                    // InternalMachineLearningLanguage.g:12934:41: ( '\\r' )? '\\n'
                    {
                    // InternalMachineLearningLanguage.g:12934:41: ( '\\r' )?
                    int alt15=2;
                    int LA15_0 = input.LA(1);

                    if ( (LA15_0=='\r') ) {
                        alt15=1;
                    }
                    switch (alt15) {
                        case 1 :
                            // InternalMachineLearningLanguage.g:12934:41: '\\r'
                            {
                            match('\r'); 

                            }
                            break;

                    }

                    match('\n'); 

                    }
                    break;

            }


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_SL_COMMENT"

    // $ANTLR start "RULE_WS"
    public final void mRULE_WS() throws RecognitionException {
        try {
            int _type = RULE_WS;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12936:9: ( ( ' ' | '\\t' | '\\r' | '\\n' )+ )
            // InternalMachineLearningLanguage.g:12936:11: ( ' ' | '\\t' | '\\r' | '\\n' )+
            {
            // InternalMachineLearningLanguage.g:12936:11: ( ' ' | '\\t' | '\\r' | '\\n' )+
            int cnt17=0;
            loop17:
            do {
                int alt17=2;
                int LA17_0 = input.LA(1);

                if ( ((LA17_0>='\t' && LA17_0<='\n')||LA17_0=='\r'||LA17_0==' ') ) {
                    alt17=1;
                }


                switch (alt17) {
            	case 1 :
            	    // InternalMachineLearningLanguage.g:
            	    {
            	    if ( (input.LA(1)>='\t' && input.LA(1)<='\n')||input.LA(1)=='\r'||input.LA(1)==' ' ) {
            	        input.consume();

            	    }
            	    else {
            	        MismatchedSetException mse = new MismatchedSetException(null,input);
            	        recover(mse);
            	        throw mse;}


            	    }
            	    break;

            	default :
            	    if ( cnt17 >= 1 ) break loop17;
                        EarlyExitException eee =
                            new EarlyExitException(17, input);
                        throw eee;
                }
                cnt17++;
            } while (true);


            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_WS"

    // $ANTLR start "RULE_ANY_OTHER"
    public final void mRULE_ANY_OTHER() throws RecognitionException {
        try {
            int _type = RULE_ANY_OTHER;
            int _channel = DEFAULT_TOKEN_CHANNEL;
            // InternalMachineLearningLanguage.g:12938:16: ( . )
            // InternalMachineLearningLanguage.g:12938:18: .
            {
            matchAny(); 

            }

            state.type = _type;
            state.channel = _channel;
        }
        finally {
        }
    }
    // $ANTLR end "RULE_ANY_OTHER"

    public void mTokens() throws RecognitionException {
        // InternalMachineLearningLanguage.g:1:8: ( T__15 | T__16 | T__17 | T__18 | T__19 | T__20 | T__21 | T__22 | T__23 | T__24 | T__25 | T__26 | T__27 | T__28 | T__29 | T__30 | T__31 | T__32 | T__33 | T__34 | T__35 | T__36 | T__37 | T__38 | T__39 | T__40 | T__41 | T__42 | T__43 | T__44 | T__45 | T__46 | T__47 | T__48 | T__49 | T__50 | T__51 | T__52 | T__53 | T__54 | T__55 | T__56 | T__57 | T__58 | T__59 | T__60 | T__61 | T__62 | T__63 | T__64 | T__65 | T__66 | T__67 | T__68 | T__69 | T__70 | T__71 | T__72 | T__73 | T__74 | T__75 | T__76 | T__77 | T__78 | T__79 | T__80 | T__81 | T__82 | T__83 | T__84 | T__85 | T__86 | T__87 | T__88 | T__89 | T__90 | T__91 | T__92 | T__93 | T__94 | T__95 | T__96 | T__97 | T__98 | T__99 | T__100 | T__101 | T__102 | T__103 | T__104 | T__105 | T__106 | T__107 | T__108 | T__109 | T__110 | T__111 | T__112 | T__113 | T__114 | T__115 | T__116 | T__117 | T__118 | RULE_INT | RULE_DOUBLE | RULE_STRING | RULE_QUOTED_ID | RULE_ID | RULE_ML_COMMENT | RULE_SL_COMMENT | RULE_WS | RULE_ANY_OTHER )
        int alt18=113;
        alt18 = dfa18.predict(input);
        switch (alt18) {
            case 1 :
                // InternalMachineLearningLanguage.g:1:10: T__15
                {
                mT__15(); 

                }
                break;
            case 2 :
                // InternalMachineLearningLanguage.g:1:16: T__16
                {
                mT__16(); 

                }
                break;
            case 3 :
                // InternalMachineLearningLanguage.g:1:22: T__17
                {
                mT__17(); 

                }
                break;
            case 4 :
                // InternalMachineLearningLanguage.g:1:28: T__18
                {
                mT__18(); 

                }
                break;
            case 5 :
                // InternalMachineLearningLanguage.g:1:34: T__19
                {
                mT__19(); 

                }
                break;
            case 6 :
                // InternalMachineLearningLanguage.g:1:40: T__20
                {
                mT__20(); 

                }
                break;
            case 7 :
                // InternalMachineLearningLanguage.g:1:46: T__21
                {
                mT__21(); 

                }
                break;
            case 8 :
                // InternalMachineLearningLanguage.g:1:52: T__22
                {
                mT__22(); 

                }
                break;
            case 9 :
                // InternalMachineLearningLanguage.g:1:58: T__23
                {
                mT__23(); 

                }
                break;
            case 10 :
                // InternalMachineLearningLanguage.g:1:64: T__24
                {
                mT__24(); 

                }
                break;
            case 11 :
                // InternalMachineLearningLanguage.g:1:70: T__25
                {
                mT__25(); 

                }
                break;
            case 12 :
                // InternalMachineLearningLanguage.g:1:76: T__26
                {
                mT__26(); 

                }
                break;
            case 13 :
                // InternalMachineLearningLanguage.g:1:82: T__27
                {
                mT__27(); 

                }
                break;
            case 14 :
                // InternalMachineLearningLanguage.g:1:88: T__28
                {
                mT__28(); 

                }
                break;
            case 15 :
                // InternalMachineLearningLanguage.g:1:94: T__29
                {
                mT__29(); 

                }
                break;
            case 16 :
                // InternalMachineLearningLanguage.g:1:100: T__30
                {
                mT__30(); 

                }
                break;
            case 17 :
                // InternalMachineLearningLanguage.g:1:106: T__31
                {
                mT__31(); 

                }
                break;
            case 18 :
                // InternalMachineLearningLanguage.g:1:112: T__32
                {
                mT__32(); 

                }
                break;
            case 19 :
                // InternalMachineLearningLanguage.g:1:118: T__33
                {
                mT__33(); 

                }
                break;
            case 20 :
                // InternalMachineLearningLanguage.g:1:124: T__34
                {
                mT__34(); 

                }
                break;
            case 21 :
                // InternalMachineLearningLanguage.g:1:130: T__35
                {
                mT__35(); 

                }
                break;
            case 22 :
                // InternalMachineLearningLanguage.g:1:136: T__36
                {
                mT__36(); 

                }
                break;
            case 23 :
                // InternalMachineLearningLanguage.g:1:142: T__37
                {
                mT__37(); 

                }
                break;
            case 24 :
                // InternalMachineLearningLanguage.g:1:148: T__38
                {
                mT__38(); 

                }
                break;
            case 25 :
                // InternalMachineLearningLanguage.g:1:154: T__39
                {
                mT__39(); 

                }
                break;
            case 26 :
                // InternalMachineLearningLanguage.g:1:160: T__40
                {
                mT__40(); 

                }
                break;
            case 27 :
                // InternalMachineLearningLanguage.g:1:166: T__41
                {
                mT__41(); 

                }
                break;
            case 28 :
                // InternalMachineLearningLanguage.g:1:172: T__42
                {
                mT__42(); 

                }
                break;
            case 29 :
                // InternalMachineLearningLanguage.g:1:178: T__43
                {
                mT__43(); 

                }
                break;
            case 30 :
                // InternalMachineLearningLanguage.g:1:184: T__44
                {
                mT__44(); 

                }
                break;
            case 31 :
                // InternalMachineLearningLanguage.g:1:190: T__45
                {
                mT__45(); 

                }
                break;
            case 32 :
                // InternalMachineLearningLanguage.g:1:196: T__46
                {
                mT__46(); 

                }
                break;
            case 33 :
                // InternalMachineLearningLanguage.g:1:202: T__47
                {
                mT__47(); 

                }
                break;
            case 34 :
                // InternalMachineLearningLanguage.g:1:208: T__48
                {
                mT__48(); 

                }
                break;
            case 35 :
                // InternalMachineLearningLanguage.g:1:214: T__49
                {
                mT__49(); 

                }
                break;
            case 36 :
                // InternalMachineLearningLanguage.g:1:220: T__50
                {
                mT__50(); 

                }
                break;
            case 37 :
                // InternalMachineLearningLanguage.g:1:226: T__51
                {
                mT__51(); 

                }
                break;
            case 38 :
                // InternalMachineLearningLanguage.g:1:232: T__52
                {
                mT__52(); 

                }
                break;
            case 39 :
                // InternalMachineLearningLanguage.g:1:238: T__53
                {
                mT__53(); 

                }
                break;
            case 40 :
                // InternalMachineLearningLanguage.g:1:244: T__54
                {
                mT__54(); 

                }
                break;
            case 41 :
                // InternalMachineLearningLanguage.g:1:250: T__55
                {
                mT__55(); 

                }
                break;
            case 42 :
                // InternalMachineLearningLanguage.g:1:256: T__56
                {
                mT__56(); 

                }
                break;
            case 43 :
                // InternalMachineLearningLanguage.g:1:262: T__57
                {
                mT__57(); 

                }
                break;
            case 44 :
                // InternalMachineLearningLanguage.g:1:268: T__58
                {
                mT__58(); 

                }
                break;
            case 45 :
                // InternalMachineLearningLanguage.g:1:274: T__59
                {
                mT__59(); 

                }
                break;
            case 46 :
                // InternalMachineLearningLanguage.g:1:280: T__60
                {
                mT__60(); 

                }
                break;
            case 47 :
                // InternalMachineLearningLanguage.g:1:286: T__61
                {
                mT__61(); 

                }
                break;
            case 48 :
                // InternalMachineLearningLanguage.g:1:292: T__62
                {
                mT__62(); 

                }
                break;
            case 49 :
                // InternalMachineLearningLanguage.g:1:298: T__63
                {
                mT__63(); 

                }
                break;
            case 50 :
                // InternalMachineLearningLanguage.g:1:304: T__64
                {
                mT__64(); 

                }
                break;
            case 51 :
                // InternalMachineLearningLanguage.g:1:310: T__65
                {
                mT__65(); 

                }
                break;
            case 52 :
                // InternalMachineLearningLanguage.g:1:316: T__66
                {
                mT__66(); 

                }
                break;
            case 53 :
                // InternalMachineLearningLanguage.g:1:322: T__67
                {
                mT__67(); 

                }
                break;
            case 54 :
                // InternalMachineLearningLanguage.g:1:328: T__68
                {
                mT__68(); 

                }
                break;
            case 55 :
                // InternalMachineLearningLanguage.g:1:334: T__69
                {
                mT__69(); 

                }
                break;
            case 56 :
                // InternalMachineLearningLanguage.g:1:340: T__70
                {
                mT__70(); 

                }
                break;
            case 57 :
                // InternalMachineLearningLanguage.g:1:346: T__71
                {
                mT__71(); 

                }
                break;
            case 58 :
                // InternalMachineLearningLanguage.g:1:352: T__72
                {
                mT__72(); 

                }
                break;
            case 59 :
                // InternalMachineLearningLanguage.g:1:358: T__73
                {
                mT__73(); 

                }
                break;
            case 60 :
                // InternalMachineLearningLanguage.g:1:364: T__74
                {
                mT__74(); 

                }
                break;
            case 61 :
                // InternalMachineLearningLanguage.g:1:370: T__75
                {
                mT__75(); 

                }
                break;
            case 62 :
                // InternalMachineLearningLanguage.g:1:376: T__76
                {
                mT__76(); 

                }
                break;
            case 63 :
                // InternalMachineLearningLanguage.g:1:382: T__77
                {
                mT__77(); 

                }
                break;
            case 64 :
                // InternalMachineLearningLanguage.g:1:388: T__78
                {
                mT__78(); 

                }
                break;
            case 65 :
                // InternalMachineLearningLanguage.g:1:394: T__79
                {
                mT__79(); 

                }
                break;
            case 66 :
                // InternalMachineLearningLanguage.g:1:400: T__80
                {
                mT__80(); 

                }
                break;
            case 67 :
                // InternalMachineLearningLanguage.g:1:406: T__81
                {
                mT__81(); 

                }
                break;
            case 68 :
                // InternalMachineLearningLanguage.g:1:412: T__82
                {
                mT__82(); 

                }
                break;
            case 69 :
                // InternalMachineLearningLanguage.g:1:418: T__83
                {
                mT__83(); 

                }
                break;
            case 70 :
                // InternalMachineLearningLanguage.g:1:424: T__84
                {
                mT__84(); 

                }
                break;
            case 71 :
                // InternalMachineLearningLanguage.g:1:430: T__85
                {
                mT__85(); 

                }
                break;
            case 72 :
                // InternalMachineLearningLanguage.g:1:436: T__86
                {
                mT__86(); 

                }
                break;
            case 73 :
                // InternalMachineLearningLanguage.g:1:442: T__87
                {
                mT__87(); 

                }
                break;
            case 74 :
                // InternalMachineLearningLanguage.g:1:448: T__88
                {
                mT__88(); 

                }
                break;
            case 75 :
                // InternalMachineLearningLanguage.g:1:454: T__89
                {
                mT__89(); 

                }
                break;
            case 76 :
                // InternalMachineLearningLanguage.g:1:460: T__90
                {
                mT__90(); 

                }
                break;
            case 77 :
                // InternalMachineLearningLanguage.g:1:466: T__91
                {
                mT__91(); 

                }
                break;
            case 78 :
                // InternalMachineLearningLanguage.g:1:472: T__92
                {
                mT__92(); 

                }
                break;
            case 79 :
                // InternalMachineLearningLanguage.g:1:478: T__93
                {
                mT__93(); 

                }
                break;
            case 80 :
                // InternalMachineLearningLanguage.g:1:484: T__94
                {
                mT__94(); 

                }
                break;
            case 81 :
                // InternalMachineLearningLanguage.g:1:490: T__95
                {
                mT__95(); 

                }
                break;
            case 82 :
                // InternalMachineLearningLanguage.g:1:496: T__96
                {
                mT__96(); 

                }
                break;
            case 83 :
                // InternalMachineLearningLanguage.g:1:502: T__97
                {
                mT__97(); 

                }
                break;
            case 84 :
                // InternalMachineLearningLanguage.g:1:508: T__98
                {
                mT__98(); 

                }
                break;
            case 85 :
                // InternalMachineLearningLanguage.g:1:514: T__99
                {
                mT__99(); 

                }
                break;
            case 86 :
                // InternalMachineLearningLanguage.g:1:520: T__100
                {
                mT__100(); 

                }
                break;
            case 87 :
                // InternalMachineLearningLanguage.g:1:527: T__101
                {
                mT__101(); 

                }
                break;
            case 88 :
                // InternalMachineLearningLanguage.g:1:534: T__102
                {
                mT__102(); 

                }
                break;
            case 89 :
                // InternalMachineLearningLanguage.g:1:541: T__103
                {
                mT__103(); 

                }
                break;
            case 90 :
                // InternalMachineLearningLanguage.g:1:548: T__104
                {
                mT__104(); 

                }
                break;
            case 91 :
                // InternalMachineLearningLanguage.g:1:555: T__105
                {
                mT__105(); 

                }
                break;
            case 92 :
                // InternalMachineLearningLanguage.g:1:562: T__106
                {
                mT__106(); 

                }
                break;
            case 93 :
                // InternalMachineLearningLanguage.g:1:569: T__107
                {
                mT__107(); 

                }
                break;
            case 94 :
                // InternalMachineLearningLanguage.g:1:576: T__108
                {
                mT__108(); 

                }
                break;
            case 95 :
                // InternalMachineLearningLanguage.g:1:583: T__109
                {
                mT__109(); 

                }
                break;
            case 96 :
                // InternalMachineLearningLanguage.g:1:590: T__110
                {
                mT__110(); 

                }
                break;
            case 97 :
                // InternalMachineLearningLanguage.g:1:597: T__111
                {
                mT__111(); 

                }
                break;
            case 98 :
                // InternalMachineLearningLanguage.g:1:604: T__112
                {
                mT__112(); 

                }
                break;
            case 99 :
                // InternalMachineLearningLanguage.g:1:611: T__113
                {
                mT__113(); 

                }
                break;
            case 100 :
                // InternalMachineLearningLanguage.g:1:618: T__114
                {
                mT__114(); 

                }
                break;
            case 101 :
                // InternalMachineLearningLanguage.g:1:625: T__115
                {
                mT__115(); 

                }
                break;
            case 102 :
                // InternalMachineLearningLanguage.g:1:632: T__116
                {
                mT__116(); 

                }
                break;
            case 103 :
                // InternalMachineLearningLanguage.g:1:639: T__117
                {
                mT__117(); 

                }
                break;
            case 104 :
                // InternalMachineLearningLanguage.g:1:646: T__118
                {
                mT__118(); 

                }
                break;
            case 105 :
                // InternalMachineLearningLanguage.g:1:653: RULE_INT
                {
                mRULE_INT(); 

                }
                break;
            case 106 :
                // InternalMachineLearningLanguage.g:1:662: RULE_DOUBLE
                {
                mRULE_DOUBLE(); 

                }
                break;
            case 107 :
                // InternalMachineLearningLanguage.g:1:674: RULE_STRING
                {
                mRULE_STRING(); 

                }
                break;
            case 108 :
                // InternalMachineLearningLanguage.g:1:686: RULE_QUOTED_ID
                {
                mRULE_QUOTED_ID(); 

                }
                break;
            case 109 :
                // InternalMachineLearningLanguage.g:1:701: RULE_ID
                {
                mRULE_ID(); 

                }
                break;
            case 110 :
                // InternalMachineLearningLanguage.g:1:709: RULE_ML_COMMENT
                {
                mRULE_ML_COMMENT(); 

                }
                break;
            case 111 :
                // InternalMachineLearningLanguage.g:1:725: RULE_SL_COMMENT
                {
                mRULE_SL_COMMENT(); 

                }
                break;
            case 112 :
                // InternalMachineLearningLanguage.g:1:741: RULE_WS
                {
                mRULE_WS(); 

                }
                break;
            case 113 :
                // InternalMachineLearningLanguage.g:1:749: RULE_ANY_OTHER
                {
                mRULE_ANY_OTHER(); 

                }
                break;

        }

    }


    protected DFA8 dfa8 = new DFA8(this);
    protected DFA18 dfa18 = new DFA18(this);
    static final String DFA8_eotS =
        "\4\uffff";
    static final String DFA8_eofS =
        "\4\uffff";
    static final String DFA8_minS =
        "\1\60\1\56\2\uffff";
    static final String DFA8_maxS =
        "\1\71\1\145\2\uffff";
    static final String DFA8_acceptS =
        "\2\uffff\1\1\1\2";
    static final String DFA8_specialS =
        "\4\uffff}>";
    static final String[] DFA8_transitionS = {
            "\12\1",
            "\1\3\1\uffff\12\1\53\uffff\1\2",
            "",
            ""
    };

    static final short[] DFA8_eot = DFA.unpackEncodedString(DFA8_eotS);
    static final short[] DFA8_eof = DFA.unpackEncodedString(DFA8_eofS);
    static final char[] DFA8_min = DFA.unpackEncodedStringToUnsignedChars(DFA8_minS);
    static final char[] DFA8_max = DFA.unpackEncodedStringToUnsignedChars(DFA8_maxS);
    static final short[] DFA8_accept = DFA.unpackEncodedString(DFA8_acceptS);
    static final short[] DFA8_special = DFA.unpackEncodedString(DFA8_specialS);
    static final short[][] DFA8_transition;

    static {
        int numStates = DFA8_transitionS.length;
        DFA8_transition = new short[numStates][];
        for (int i=0; i<numStates; i++) {
            DFA8_transition[i] = DFA.unpackEncodedString(DFA8_transitionS[i]);
        }
    }

    class DFA8 extends DFA {

        public DFA8(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 8;
            this.eot = DFA8_eot;
            this.eof = DFA8_eof;
            this.min = DFA8_min;
            this.max = DFA8_max;
            this.accept = DFA8_accept;
            this.special = DFA8_special;
            this.transition = DFA8_transition;
        }
        public String getDescription() {
            return "12924:15: ( ( RULE_DIGIT )+ RULE_EXPONENT | ( RULE_DIGIT )+ '.' ( RULE_DIGIT )* ( RULE_EXPONENT )? )";
        }
    }
    static final String DFA18_eotS =
        "\1\uffff\1\102\1\105\1\uffff\1\110\1\112\3\uffff\1\120\1\uffff\1\122\1\123\1\124\1\125\1\126\1\127\1\130\1\131\1\132\1\134\1\137\1\141\1\uffff\1\143\1\147\1\154\1\155\1\156\1\uffff\1\103\1\uffff\3\103\1\uffff\3\103\2\uffff\1\103\1\uffff\3\103\2\uffff\3\103\1\u0091\1\103\1\u0095\2\uffff\1\u0098\2\75\3\uffff\4\103\31\uffff\1\u00a3\1\uffff\2\103\1\uffff\1\103\3\uffff\3\103\1\uffff\4\103\4\uffff\4\103\1\uffff\4\103\1\uffff\1\u00be\5\103\2\uffff\1\u00c4\2\103\1\uffff\3\103\1\u00ca\2\103\2\uffff\1\u00ce\2\103\1\uffff\2\103\6\uffff\1\u0098\3\uffff\3\103\1\u00d6\1\103\1\uffff\7\103\1\u00e1\1\103\1\u00e3\6\103\1\u00ea\1\u00eb\1\u00ec\6\103\1\u00f3\1\uffff\5\103\1\uffff\5\103\1\uffff\3\103\1\uffff\1\u0102\1\u0103\4\103\1\u0109\1\uffff\1\u010a\5\103\1\u0110\3\103\1\uffff\1\103\1\uffff\2\103\1\u0117\1\u0119\2\103\3\uffff\1\u011c\5\103\1\uffff\6\103\1\u0128\1\u0129\5\103\1\u012f\2\uffff\2\103\1\u0132\1\u0133\1\103\2\uffff\1\u0135\2\103\1\u0138\1\103\1\uffff\3\103\1\u013d\2\103\1\uffff\1\u0140\1\uffff\2\103\1\uffff\2\103\1\u0145\10\103\2\uffff\1\u014f\1\u0150\2\103\1\u0153\1\uffff\1\u0154\1\103\2\uffff\1\103\1\uffff\1\103\1\u0158\1\uffff\4\103\1\uffff\2\103\1\uffff\1\u015f\3\103\1\uffff\2\103\1\u0165\1\u0166\4\103\1\u016b\2\uffff\2\103\2\uffff\3\103\1\uffff\4\103\1\u0175\1\103\1\uffff\1\u0177\4\103\2\uffff\2\103\1\u017e\1\u017f\1\uffff\1\u0180\2\103\1\u0183\1\103\1\u0185\3\103\1\uffff\1\103\1\uffff\3\103\1\u018d\1\u018e\1\u0190\3\uffff\2\103\1\uffff\1\u0193\1\uffff\2\103\1\u0196\1\u0197\1\u0198\1\103\1\u019a\4\uffff\2\103\1\uffff\1\103\1\u019e\3\uffff\1\u019f\1\uffff\1\u01a0\1\u01a1\1\u01a2\5\uffff";
    static final String DFA18_eofS =
        "\u01a3\uffff";
    static final String DFA18_minS =
        "\1\0\1\60\1\75\1\uffff\2\75\3\uffff\1\52\1\uffff\14\60\1\uffff\5\60\1\uffff\1\141\1\uffff\1\157\1\163\1\156\1\uffff\1\155\1\160\1\145\2\uffff\1\145\1\uffff\1\151\2\145\2\uffff\1\122\1\117\1\116\1\101\1\141\1\75\2\uffff\1\56\2\0\3\uffff\1\154\1\141\1\157\1\162\31\uffff\1\60\1\uffff\1\163\1\155\1\uffff\1\144\3\uffff\1\160\1\164\1\145\1\uffff\1\163\1\144\1\162\1\154\4\uffff\1\145\1\154\1\145\1\155\1\uffff\1\146\1\145\1\144\1\145\1\uffff\1\60\1\160\2\164\1\141\1\164\2\uffff\1\60\1\163\1\165\1\uffff\1\164\1\151\1\147\1\60\1\157\1\141\2\uffff\1\60\1\122\1\104\1\uffff\1\154\1\151\6\uffff\1\56\3\uffff\1\163\1\164\1\155\1\60\1\141\1\uffff\1\145\1\160\2\145\1\150\1\144\1\145\1\60\1\141\1\60\1\143\1\151\1\146\1\160\1\151\1\160\3\60\1\155\1\143\1\162\1\165\1\162\1\164\1\60\1\uffff\1\157\1\160\1\151\1\162\1\145\1\uffff\1\164\1\145\1\150\1\164\1\151\1\uffff\1\154\1\141\1\144\1\uffff\2\60\1\151\1\144\1\145\1\165\1\60\1\uffff\1\60\1\163\1\157\3\154\1\60\1\141\1\151\1\163\1\uffff\1\171\1\uffff\1\151\1\141\2\60\1\156\1\154\3\uffff\1\60\1\165\1\145\1\164\1\145\1\141\1\uffff\1\162\1\165\1\157\1\156\1\162\1\151\2\60\1\145\1\156\1\145\1\155\1\163\1\60\2\uffff\1\145\1\144\2\60\1\162\2\uffff\1\60\1\156\1\145\1\60\1\151\1\uffff\1\162\1\143\1\163\1\60\1\146\1\154\1\uffff\1\60\1\uffff\1\147\1\145\1\uffff\1\164\1\163\1\60\1\155\1\156\2\164\1\156\1\151\1\141\1\156\2\uffff\2\60\1\141\1\160\1\60\1\uffff\1\60\1\141\2\uffff\1\145\1\uffff\1\145\1\60\1\uffff\1\156\1\141\1\164\1\151\1\uffff\1\171\1\151\1\uffff\1\60\1\163\1\151\1\163\1\uffff\1\145\1\143\2\60\1\141\1\156\1\154\1\147\1\60\2\uffff\1\156\1\154\2\uffff\1\164\1\163\1\156\1\uffff\1\145\1\164\1\151\1\156\1\60\1\163\1\uffff\1\60\1\156\1\151\1\156\1\145\2\uffff\1\154\1\147\2\60\1\uffff\1\60\2\151\1\60\1\164\1\60\1\151\1\156\1\147\1\uffff\1\145\1\uffff\1\147\1\157\1\164\2\60\1\55\3\uffff\1\156\1\157\1\uffff\1\60\1\uffff\1\157\1\147\3\60\1\156\1\60\4\uffff\1\147\1\156\1\uffff\1\156\1\60\3\uffff\1\60\1\uffff\3\60\5\uffff";
    static final String DFA18_maxS =
        "\1\uffff\1\172\1\75\1\uffff\2\75\3\uffff\1\57\1\uffff\14\172\1\uffff\5\172\1\uffff\1\164\1\uffff\1\157\1\163\1\170\1\uffff\1\156\1\165\1\151\2\uffff\1\162\1\uffff\1\162\1\171\1\145\2\uffff\1\122\1\117\1\116\1\172\1\157\1\75\2\uffff\1\145\2\uffff\3\uffff\1\154\1\141\1\157\1\162\31\uffff\1\172\1\uffff\1\163\1\155\1\uffff\1\144\3\uffff\1\160\1\164\1\145\1\uffff\1\163\1\144\1\162\1\154\4\uffff\1\145\2\162\1\155\1\uffff\1\146\1\145\1\165\1\160\1\uffff\1\172\1\160\2\164\1\141\1\164\2\uffff\1\172\1\163\1\165\1\uffff\1\164\1\151\1\147\1\172\1\157\1\163\2\uffff\1\172\1\122\1\104\1\uffff\1\154\1\151\6\uffff\1\145\3\uffff\1\163\1\164\1\155\1\172\1\141\1\uffff\1\145\1\160\1\165\1\145\1\150\1\160\1\145\1\172\1\141\1\172\1\143\1\151\1\146\1\160\1\151\1\160\3\172\1\155\1\143\1\162\1\165\1\162\1\164\1\172\1\uffff\1\157\1\160\1\151\1\162\1\145\1\uffff\1\164\1\145\1\150\1\164\1\151\1\uffff\1\154\1\141\1\154\1\uffff\2\172\1\165\1\144\1\145\1\165\1\172\1\uffff\1\172\1\163\1\157\3\154\1\172\1\141\1\151\1\163\1\uffff\1\171\1\uffff\1\151\1\141\2\172\1\156\1\154\3\uffff\1\172\1\165\1\145\1\164\1\145\1\141\1\uffff\1\162\1\165\1\157\1\156\1\162\1\151\2\172\1\145\1\156\1\145\1\155\1\163\1\172\2\uffff\1\145\1\144\2\172\1\162\2\uffff\1\172\1\156\1\145\1\172\1\151\1\uffff\1\162\1\143\1\163\1\172\1\146\1\154\1\uffff\1\172\1\uffff\1\147\1\145\1\uffff\1\164\1\163\1\172\1\155\1\156\2\164\1\156\1\151\1\141\1\156\2\uffff\2\172\1\141\1\160\1\172\1\uffff\1\172\1\141\2\uffff\1\145\1\uffff\1\145\1\172\1\uffff\1\156\1\141\1\164\1\151\1\uffff\1\171\1\151\1\uffff\1\172\1\163\1\151\1\163\1\uffff\1\145\1\143\2\172\1\141\1\156\1\154\1\147\1\172\2\uffff\1\156\1\154\2\uffff\1\164\1\163\1\156\1\uffff\1\145\1\164\1\151\1\156\1\172\1\163\1\uffff\1\172\1\156\1\151\1\156\1\145\2\uffff\1\154\1\147\2\172\1\uffff\1\172\2\151\1\172\1\164\1\172\1\151\1\156\1\147\1\uffff\1\145\1\uffff\1\147\1\157\1\164\3\172\3\uffff\1\156\1\157\1\uffff\1\172\1\uffff\1\157\1\147\3\172\1\156\1\172\4\uffff\1\147\1\156\1\uffff\1\156\1\172\3\uffff\1\172\1\uffff\3\172\5\uffff";
    static final String DFA18_acceptS =
        "\3\uffff\1\4\2\uffff\1\10\1\11\1\12\1\uffff\1\14\14\uffff\1\32\5\uffff\1\42\1\uffff\1\45\3\uffff\1\52\3\uffff\1\60\1\61\1\uffff\1\64\3\uffff\1\110\1\111\6\uffff\1\124\1\140\3\uffff\1\155\1\160\1\161\4\uffff\1\35\1\155\1\3\1\2\1\4\1\5\1\146\1\6\1\7\1\10\1\11\1\12\1\156\1\157\1\13\1\14\1\15\1\16\1\17\1\20\1\21\1\22\1\23\1\24\1\25\1\uffff\1\27\2\uffff\1\30\1\uffff\1\31\1\32\1\33\3\uffff\1\34\4\uffff\1\36\1\37\1\40\1\42\4\uffff\1\45\4\uffff\1\52\6\uffff\1\60\1\61\3\uffff\1\64\6\uffff\1\110\1\111\3\uffff\1\115\2\uffff\1\123\1\125\1\124\1\140\1\151\1\152\1\uffff\1\153\1\154\1\160\5\uffff\1\26\32\uffff\1\102\5\uffff\1\63\5\uffff\1\104\3\uffff\1\112\7\uffff\1\101\12\uffff\1\70\1\uffff\1\145\6\uffff\1\46\1\47\1\51\6\uffff\1\132\16\uffff\1\113\1\114\5\uffff\1\57\1\121\5\uffff\1\116\6\uffff\1\117\1\uffff\1\75\2\uffff\1\126\13\uffff\1\147\1\66\5\uffff\1\133\2\uffff\1\135\1\1\1\uffff\1\50\2\uffff\1\44\4\uffff\1\136\2\uffff\1\71\4\uffff\1\53\11\uffff\1\105\1\72\2\uffff\1\77\1\120\3\uffff\1\41\6\uffff\1\130\5\uffff\1\137\1\55\4\uffff\1\100\11\uffff\1\43\1\uffff\1\106\6\uffff\1\127\1\65\1\134\2\uffff\1\54\1\uffff\1\74\7\uffff\1\122\1\150\1\141\1\56\2\uffff\1\76\2\uffff\1\67\1\62\1\107\1\uffff\1\103\3\uffff\1\144\1\131\1\73\1\142\1\143";
    static final String DFA18_specialS =
        "\1\2\70\uffff\1\0\1\1\u0168\uffff}>";
    static final String[] DFA18_transitionS = {
            "\11\75\2\74\2\75\1\74\22\75\1\74\1\4\1\71\2\75\1\12\1\75\1\72\1\56\1\57\1\10\1\6\1\52\1\7\1\67\1\11\12\70\1\65\1\43\1\5\1\3\1\2\1\75\1\66\1\62\3\73\1\15\1\73\1\20\5\73\1\21\1\73\1\60\1\16\3\73\1\17\3\73\1\61\1\13\1\14\1\47\1\75\1\50\1\63\1\73\1\75\1\32\1\54\1\25\1\24\1\42\1\1\1\40\1\23\1\44\1\73\1\22\1\46\1\26\1\30\1\45\1\31\1\73\1\55\1\36\1\51\1\41\1\64\1\53\1\73\1\34\1\33\1\35\1\75\1\37\67\75\1\27\uff4a\75",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\1\76\3\103\1\77\11\103\1\101\2\103\1\100\10\103",
            "\1\104",
            "",
            "\1\107",
            "\1\111",
            "",
            "",
            "",
            "\1\116\4\uffff\1\117",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\1\133\31\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\1\135\15\103\1\136\13\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\16\103\1\140\13\103",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\1\145\7\103\1\144\10\103\1\146\10\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\13\103\1\153\1\103\1\151\3\103\1\152\1\150\7\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\1\163\3\uffff\1\161\12\uffff\1\160\3\uffff\1\162",
            "",
            "\1\165",
            "\1\166",
            "\1\167\11\uffff\1\170",
            "",
            "\1\173\1\172",
            "\1\175\4\uffff\1\174",
            "\1\176\3\uffff\1\177",
            "",
            "",
            "\1\u0083\11\uffff\1\u0082\2\uffff\1\u0084",
            "",
            "\1\u0086\10\uffff\1\u0087",
            "\1\u0088\11\uffff\1\u008a\11\uffff\1\u0089",
            "\1\u008b",
            "",
            "",
            "\1\u008e",
            "\1\u008f",
            "\1\u0090",
            "\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0092\15\uffff\1\u0093",
            "\1\u0094",
            "",
            "",
            "\1\u0099\1\uffff\12\u009a\53\uffff\1\u0099",
            "\0\u009b",
            "\0\u009c",
            "",
            "",
            "",
            "\1\u009e",
            "\1\u009f",
            "\1\u00a0",
            "\1\u00a1",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\23\103\1\u00a2\6\103",
            "",
            "\1\u00a4",
            "\1\u00a5",
            "",
            "\1\u00a6",
            "",
            "",
            "",
            "\1\u00a7",
            "\1\u00a8",
            "\1\u00a9",
            "",
            "\1\u00aa",
            "\1\u00ab",
            "\1\u00ac",
            "\1\u00ad",
            "",
            "",
            "",
            "",
            "\1\u00ae",
            "\1\u00b0\5\uffff\1\u00af",
            "\1\u00b1\14\uffff\1\u00b2",
            "\1\u00b3",
            "",
            "\1\u00b4",
            "\1\u00b5",
            "\1\u00b6\20\uffff\1\u00b7",
            "\1\u00b8\12\uffff\1\u00b9",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\2\103\1\u00bb\14\103\1\u00ba\2\103\1\u00bc\1\u00bd\6\103",
            "\1\u00bf",
            "\1\u00c0",
            "\1\u00c1",
            "\1\u00c2",
            "\1\u00c3",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00c5",
            "\1\u00c6",
            "",
            "\1\u00c7",
            "\1\u00c8",
            "\1\u00c9",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00cb",
            "\1\u00cd\21\uffff\1\u00cc",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00cf",
            "\1\u00d0",
            "",
            "\1\u00d1",
            "\1\u00d2",
            "",
            "",
            "",
            "",
            "",
            "",
            "\1\u0099\1\uffff\12\u009a\53\uffff\1\u0099",
            "",
            "",
            "",
            "\1\u00d3",
            "\1\u00d4",
            "\1\u00d5",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00d7",
            "",
            "\1\u00d8",
            "\1\u00d9",
            "\1\u00db\17\uffff\1\u00da",
            "\1\u00dc",
            "\1\u00dd",
            "\1\u00df\13\uffff\1\u00de",
            "\1\u00e0",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00e2",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00e4",
            "\1\u00e5",
            "\1\u00e6",
            "\1\u00e7",
            "\1\u00e8",
            "\1\u00e9",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u00ed",
            "\1\u00ee",
            "\1\u00ef",
            "\1\u00f0",
            "\1\u00f1",
            "\1\u00f2",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\1\u00f4",
            "\1\u00f5",
            "\1\u00f6",
            "\1\u00f7",
            "\1\u00f8",
            "",
            "\1\u00f9",
            "\1\u00fa",
            "\1\u00fb",
            "\1\u00fc",
            "\1\u00fd",
            "",
            "\1\u00fe",
            "\1\u00ff",
            "\1\u0100\7\uffff\1\u0101",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0105\13\uffff\1\u0104",
            "\1\u0106",
            "\1\u0107",
            "\1\u0108",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u010b",
            "\1\u010c",
            "\1\u010d",
            "\1\u010e",
            "\1\u010f",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0111",
            "\1\u0112",
            "\1\u0113",
            "",
            "\1\u0114",
            "",
            "\1\u0115",
            "\1\u0116",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\22\103\1\u0118\7\103",
            "\1\u011a",
            "\1\u011b",
            "",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u011d",
            "\1\u011e",
            "\1\u011f",
            "\1\u0120",
            "\1\u0121",
            "",
            "\1\u0122",
            "\1\u0123",
            "\1\u0124",
            "\1\u0125",
            "\1\u0126",
            "\1\u0127",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u012a",
            "\1\u012b",
            "\1\u012c",
            "\1\u012d",
            "\1\u012e",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "\1\u0130",
            "\1\u0131",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0134",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0136",
            "\1\u0137",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0139",
            "",
            "\1\u013a",
            "\1\u013b",
            "\1\u013c",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u013e",
            "\1\u013f",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\1\u0141",
            "\1\u0142",
            "",
            "\1\u0143",
            "\1\u0144",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0146",
            "\1\u0147",
            "\1\u0148",
            "\1\u0149",
            "\1\u014a",
            "\1\u014b",
            "\1\u014c",
            "\1\u014d",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\22\103\1\u014e\7\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0151",
            "\1\u0152",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0155",
            "",
            "",
            "\1\u0156",
            "",
            "\1\u0157",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\1\u0159",
            "\1\u015a",
            "\1\u015b",
            "\1\u015c",
            "",
            "\1\u015d",
            "\1\u015e",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0160",
            "\1\u0161",
            "\1\u0162",
            "",
            "\1\u0163",
            "\1\u0164",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0167",
            "\1\u0168",
            "\1\u0169",
            "\1\u016a",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "\1\u016c",
            "\1\u016d",
            "",
            "",
            "\1\u016e",
            "\1\u016f",
            "\1\u0170",
            "",
            "\1\u0171",
            "\1\u0172",
            "\1\u0173",
            "\1\u0174",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0176",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0178",
            "\1\u0179",
            "\1\u017a",
            "\1\u017b",
            "",
            "",
            "\1\u017c",
            "\1\u017d",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0181",
            "\1\u0182",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0184",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0186",
            "\1\u0187",
            "\1\u0188",
            "",
            "\1\u0189",
            "",
            "\1\u018a",
            "\1\u018b",
            "\1\u018c",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u018f\2\uffff\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "",
            "\1\u0191",
            "\1\u0192",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\1\u0194",
            "\1\u0195",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\1\u0199",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "",
            "",
            "\1\u019b",
            "\1\u019c",
            "",
            "\1\u019d",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "\12\103\7\uffff\32\103\4\uffff\1\103\1\uffff\32\103",
            "",
            "",
            "",
            "",
            ""
    };

    static final short[] DFA18_eot = DFA.unpackEncodedString(DFA18_eotS);
    static final short[] DFA18_eof = DFA.unpackEncodedString(DFA18_eofS);
    static final char[] DFA18_min = DFA.unpackEncodedStringToUnsignedChars(DFA18_minS);
    static final char[] DFA18_max = DFA.unpackEncodedStringToUnsignedChars(DFA18_maxS);
    static final short[] DFA18_accept = DFA.unpackEncodedString(DFA18_acceptS);
    static final short[] DFA18_special = DFA.unpackEncodedString(DFA18_specialS);
    static final short[][] DFA18_transition;

    static {
        int numStates = DFA18_transitionS.length;
        DFA18_transition = new short[numStates][];
        for (int i=0; i<numStates; i++) {
            DFA18_transition[i] = DFA.unpackEncodedString(DFA18_transitionS[i]);
        }
    }

    class DFA18 extends DFA {

        public DFA18(BaseRecognizer recognizer) {
            this.recognizer = recognizer;
            this.decisionNumber = 18;
            this.eot = DFA18_eot;
            this.eof = DFA18_eof;
            this.min = DFA18_min;
            this.max = DFA18_max;
            this.accept = DFA18_accept;
            this.special = DFA18_special;
            this.transition = DFA18_transition;
        }
        public String getDescription() {
            return "1:1: Tokens : ( T__15 | T__16 | T__17 | T__18 | T__19 | T__20 | T__21 | T__22 | T__23 | T__24 | T__25 | T__26 | T__27 | T__28 | T__29 | T__30 | T__31 | T__32 | T__33 | T__34 | T__35 | T__36 | T__37 | T__38 | T__39 | T__40 | T__41 | T__42 | T__43 | T__44 | T__45 | T__46 | T__47 | T__48 | T__49 | T__50 | T__51 | T__52 | T__53 | T__54 | T__55 | T__56 | T__57 | T__58 | T__59 | T__60 | T__61 | T__62 | T__63 | T__64 | T__65 | T__66 | T__67 | T__68 | T__69 | T__70 | T__71 | T__72 | T__73 | T__74 | T__75 | T__76 | T__77 | T__78 | T__79 | T__80 | T__81 | T__82 | T__83 | T__84 | T__85 | T__86 | T__87 | T__88 | T__89 | T__90 | T__91 | T__92 | T__93 | T__94 | T__95 | T__96 | T__97 | T__98 | T__99 | T__100 | T__101 | T__102 | T__103 | T__104 | T__105 | T__106 | T__107 | T__108 | T__109 | T__110 | T__111 | T__112 | T__113 | T__114 | T__115 | T__116 | T__117 | T__118 | RULE_INT | RULE_DOUBLE | RULE_STRING | RULE_QUOTED_ID | RULE_ID | RULE_ML_COMMENT | RULE_SL_COMMENT | RULE_WS | RULE_ANY_OTHER );";
        }
        public int specialStateTransition(int s, IntStream _input) throws NoViableAltException {
            IntStream input = _input;
        	int _s = s;
            switch ( s ) {
                    case 0 : 
                        int LA18_57 = input.LA(1);

                        s = -1;
                        if ( ((LA18_57>='\u0000' && LA18_57<='\uFFFF')) ) {s = 155;}

                        else s = 61;

                        if ( s>=0 ) return s;
                        break;
                    case 1 : 
                        int LA18_58 = input.LA(1);

                        s = -1;
                        if ( ((LA18_58>='\u0000' && LA18_58<='\uFFFF')) ) {s = 156;}

                        else s = 61;

                        if ( s>=0 ) return s;
                        break;
                    case 2 : 
                        int LA18_0 = input.LA(1);

                        s = -1;
                        if ( (LA18_0=='f') ) {s = 1;}

                        else if ( (LA18_0=='>') ) {s = 2;}

                        else if ( (LA18_0=='=') ) {s = 3;}

                        else if ( (LA18_0=='!') ) {s = 4;}

                        else if ( (LA18_0=='<') ) {s = 5;}

                        else if ( (LA18_0=='+') ) {s = 6;}

                        else if ( (LA18_0=='-') ) {s = 7;}

                        else if ( (LA18_0=='*') ) {s = 8;}

                        else if ( (LA18_0=='/') ) {s = 9;}

                        else if ( (LA18_0=='%') ) {s = 10;}

                        else if ( (LA18_0=='Y') ) {s = 11;}

                        else if ( (LA18_0=='Z') ) {s = 12;}

                        else if ( (LA18_0=='E') ) {s = 13;}

                        else if ( (LA18_0=='P') ) {s = 14;}

                        else if ( (LA18_0=='T') ) {s = 15;}

                        else if ( (LA18_0=='G') ) {s = 16;}

                        else if ( (LA18_0=='M') ) {s = 17;}

                        else if ( (LA18_0=='k') ) {s = 18;}

                        else if ( (LA18_0=='h') ) {s = 19;}

                        else if ( (LA18_0=='d') ) {s = 20;}

                        else if ( (LA18_0=='c') ) {s = 21;}

                        else if ( (LA18_0=='m') ) {s = 22;}

                        else if ( (LA18_0=='\u00B5') ) {s = 23;}

                        else if ( (LA18_0=='n') ) {s = 24;}

                        else if ( (LA18_0=='p') ) {s = 25;}

                        else if ( (LA18_0=='a') ) {s = 26;}

                        else if ( (LA18_0=='z') ) {s = 27;}

                        else if ( (LA18_0=='y') ) {s = 28;}

                        else if ( (LA18_0=='{') ) {s = 29;}

                        else if ( (LA18_0=='s') ) {s = 30;}

                        else if ( (LA18_0=='}') ) {s = 31;}

                        else if ( (LA18_0=='g') ) {s = 32;}

                        else if ( (LA18_0=='u') ) {s = 33;}

                        else if ( (LA18_0=='e') ) {s = 34;}

                        else if ( (LA18_0==';') ) {s = 35;}

                        else if ( (LA18_0=='i') ) {s = 36;}

                        else if ( (LA18_0=='o') ) {s = 37;}

                        else if ( (LA18_0=='l') ) {s = 38;}

                        else if ( (LA18_0=='[') ) {s = 39;}

                        else if ( (LA18_0==']') ) {s = 40;}

                        else if ( (LA18_0=='t') ) {s = 41;}

                        else if ( (LA18_0==',') ) {s = 42;}

                        else if ( (LA18_0=='w') ) {s = 43;}

                        else if ( (LA18_0=='b') ) {s = 44;}

                        else if ( (LA18_0=='r') ) {s = 45;}

                        else if ( (LA18_0=='(') ) {s = 46;}

                        else if ( (LA18_0==')') ) {s = 47;}

                        else if ( (LA18_0=='O') ) {s = 48;}

                        else if ( (LA18_0=='X') ) {s = 49;}

                        else if ( (LA18_0=='A') ) {s = 50;}

                        else if ( (LA18_0=='^') ) {s = 51;}

                        else if ( (LA18_0=='v') ) {s = 52;}

                        else if ( (LA18_0==':') ) {s = 53;}

                        else if ( (LA18_0=='@') ) {s = 54;}

                        else if ( (LA18_0=='.') ) {s = 55;}

                        else if ( ((LA18_0>='0' && LA18_0<='9')) ) {s = 56;}

                        else if ( (LA18_0=='\"') ) {s = 57;}

                        else if ( (LA18_0=='\'') ) {s = 58;}

                        else if ( ((LA18_0>='B' && LA18_0<='D')||LA18_0=='F'||(LA18_0>='H' && LA18_0<='L')||LA18_0=='N'||(LA18_0>='Q' && LA18_0<='S')||(LA18_0>='U' && LA18_0<='W')||LA18_0=='_'||LA18_0=='j'||LA18_0=='q'||LA18_0=='x') ) {s = 59;}

                        else if ( ((LA18_0>='\t' && LA18_0<='\n')||LA18_0=='\r'||LA18_0==' ') ) {s = 60;}

                        else if ( ((LA18_0>='\u0000' && LA18_0<='\b')||(LA18_0>='\u000B' && LA18_0<='\f')||(LA18_0>='\u000E' && LA18_0<='\u001F')||(LA18_0>='#' && LA18_0<='$')||LA18_0=='&'||LA18_0=='?'||LA18_0=='\\'||LA18_0=='`'||LA18_0=='|'||(LA18_0>='~' && LA18_0<='\u00B4')||(LA18_0>='\u00B6' && LA18_0<='\uFFFF')) ) {s = 61;}

                        if ( s>=0 ) return s;
                        break;
            }
            NoViableAltException nvae =
                new NoViableAltException(getDescription(), 18, _s, input);
            error(nvae);
            throw nvae;
        }
    }
 

}