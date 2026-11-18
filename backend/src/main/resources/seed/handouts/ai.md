## How to use this handout
Interviewers for fresher roles do not expect you to build models. They expect you to explain the basic ideas in simple words and give one small example for each. Read a section, close the page, and say it aloud in your own words.

## AI, ML and DL: the big picture
- **Artificial Intelligence (AI)**: the broad goal of making machines do tasks that need human intelligence, such as understanding language or recognising images.
- **Machine Learning (ML)**: a part of AI where the computer learns rules from data instead of a programmer writing every rule.
- **Deep Learning (DL)**: a part of ML that uses neural networks with many layers. It works very well on images, speech and text, but needs a lot of data and computing power.
- Remember it as three nested circles: AI contains ML, and ML contains DL.

## Types of learning
- **Supervised**: learns from labelled examples. Examples: spam or not spam, predicting a house price.
- **Unsupervised**: finds structure in data without labels. Example: grouping customers into segments (clustering).
- **Reinforcement**: an agent learns by trial and error, with rewards and penalties. Example: a game-playing program.
- **Classification** predicts a category. **Regression** predicts a number.

## Data and preparation
- **Features** are the inputs. The **label** (or target) is the answer we want to predict.
- Split the data into a **training set** (to learn) and a **test set** (to check on unseen data). A common split is 80/20.
- Clean the data first: fill or drop missing values, remove duplicates, and fix wrong entries.
- **Scale** numeric features so that large numbers do not dominate. **One-hot encode** categories into 0/1 columns.
- **Data leakage** means the test data influenced training. It makes the score look better than the real performance.

## Common algorithms
| Algorithm | One-line idea |
|---|---|
| Linear regression | Fits a straight line to predict a number |
| Logistic regression | Predicts the probability of a class (used for classification) |
| Decision tree | Splits the data with a series of yes/no questions |
| Random forest | Many trees vote together, which reduces overfitting |
| k-nearest neighbours | Looks at the labels of the k closest points |
| k-means | Groups data into k clusters (unsupervised) |
| Naive Bayes | Uses probabilities and assumes features are independent |
| SVM | Finds the boundary with the widest margin between classes |

## Evaluating a model
- **Accuracy** = correct predictions / all predictions. It can mislead when one class is rare: a model that always says "no fraud" is 99% accurate when 1% of cases are fraud, yet useless.
- **Confusion matrix**: true positives (TP), false positives (FP), true negatives (TN), false negatives (FN).
- **Precision** = TP / (TP + FP): of what we predicted positive, how much was right.
- **Recall** = TP / (TP + FN): of all real positives, how many we found.
- **F1 score**: the harmonic mean of precision and recall. It is low when either one is low.
- **Overfitting**: great on training data, poor on new data. Fixes: more data, a simpler model, regularisation, dropout, cross-validation.
- **Underfitting**: poor even on training data. Fixes: a more flexible model, better features, more training.
- **Cross-validation**: split into k folds, train and test k times, and average the score.

```python
tp, fp, fn = 40, 10, 10
precision = tp / (tp + fp)     # 0.8
recall = tp / (tp + fn)        # 0.8
print(precision, recall)
```

## Neural networks and deep learning
- A **neuron** multiplies the inputs by weights, adds a bias and applies an **activation function** (ReLU, sigmoid, softmax).
- Without non-linear activations, many layers would collapse into one linear step.
- **Training**: make a prediction (forward pass), measure the error with a **loss function**, find how each weight contributed (**backpropagation**), and update the weights (**gradient descent**).
- **Learning rate**: the step size. Too high and the loss jumps around. Too low and training is very slow.
- An **epoch** is one pass over all training data. A **batch** is a small group of examples used for one update.
- **Dropout** randomly switches off neurons during training to reduce overfitting.
- **CNN** (convolutional network): images. **RNN / LSTM**: sequences such as text and time series. **Transformer**: the architecture behind modern language models.

## NLP, LLMs and generative AI
- **NLP** is working with human language: chatbots, translation, sentiment analysis.
- A **Large Language Model (LLM)** is a transformer trained on huge amounts of text to predict the next token. A **token** is a word or a piece of a word.
- **Self-attention** lets every word look at every other word to decide what matters.
- **Generative AI** creates new text, images, audio or code.
- **Prompting** changes only the input. **Fine-tuning** updates the model's weights with extra data. **RAG** (Retrieval-Augmented Generation) fetches relevant documents and gives them to the model as context before it answers.
- **Hallucination**: a confident answer that is false. Always verify important facts.

## Responsible AI
- Models learn from data, so biased data gives biased results (for example in hiring or loans).
- Protect personal data, test results for different groups of people, and keep a human in the loop for important decisions.
- Be able to say honestly what a model cannot do.

## Likely interview questions
- What is the difference between AI, ML and DL?
- What is overfitting and how do you prevent it?
- Explain precision and recall with an example.
- What is the difference between supervised and unsupervised learning?
- How does gradient descent work?
- What is a hallucination in an LLM and how can you reduce it?
- Tell me about an AI tool you have used and what its limits were.

## Practice tip
If you mention a project, be ready to answer: what was the data, what was the label, which metric did you use, and how did you check that the model was not overfitting?
