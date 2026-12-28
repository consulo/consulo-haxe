class Main {
    static function main() {
        // multi-var: short declarators fill the line, long ones split one per line
        var short1 = 1, short2 = 2, short3 = 3, short4 = 4, short5 = 5, short6 = 6, short7 = 7, short8 = 8;
        var longDeclaratorOne = 640, longDeclaratorTwo = 480, longDeclaratorThree = 32, longDeclaratorFour = 60;

        // boolean chains: up to three operands stay; many operands split by count or total
        var fewOperands = short1 > short2 && short2 > short3;
        var manyOperands = short1 > short2 && short2 > short3 && short3 > short4 && short4 > short5 && short5 > short6 && short6 > short7;

        // a long line splits one operand per line when an operand is long, else fills
        var longOperand = isLongOperandOnALongLine(longDeclaratorOne, longDeclaratorTwo) && fewOperands && manyOperands;
        var longLine = isLongOperandOnALongLine(longDeclaratorOne, longDeclaratorTwo) && isLongOperandOnALongLine(longDeclaratorThree, longDeclaratorFour) && fewOperands;

        // additive chains follow the same rules with their own thresholds
        var fewTerms = short1 + short2 + short3;
        var manyTerms = short1 + short2 + short3 + short4 + short5 + short6 + short7 + short8 + longDeclaratorOne;
        var longTerm = longTermOnALongLine(longDeclaratorOne, longDeclaratorTwo) + fewTerms + manyTerms;
        var longLineOfTerms = longTermOnALongLine(longDeclaratorOne, longDeclaratorTwo) + longTermOnALongLine(longDeclaratorThree, longDeclaratorFour) + fewTerms;

        // array literals: a short list stays, many or long items go one per line, tiny or equal-length items fill after a leading break
        var shortList = [short1, short2, short3, short4];
        var manyItems = [longDeclaratorOne, longDeclaratorTwo, longDeclaratorThree, longDeclaratorFour, longDeclaratorOne, longDeclaratorTwo];
        var longItem = [isLongOperandOnALongLine(longDeclaratorOne, longDeclaratorTwo), fewOperands, manyOperands];
        var tinyItems = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40];
        var equalItems = ["item number 01", "item number 02", "item number 03", "item number 04", "item number 05", "item number 06", "item number 07", "item number 08", "item number 09", "item number 10"];

        // map literals follow the array rules on their entries
        var shortMap = [1 => short1, 2 => short2];
        var manyEntries = ["alpha" => longDeclaratorOne, "bravo" => longDeclaratorTwo, "charlie" => longDeclaratorThree, "delta" => longDeclaratorFour];

        // object literals: up to three fields on a fitting line stay, four or more go one per line
        var point = {x: short1, y: short2};
        var box = {x: short1, y: short2, width: short3, height: short4};
    }

    static function isLongOperandOnALongLine(width:Int, height:Int):Bool {
        return width > height;
    }

    static function longTermOnALongLine(width:Int, height:Int):Int {
        return width + height;
    }
}
